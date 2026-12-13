package io.github.jpdagostin0.noantifeatures.elyby

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import java.io.IOException

/**
 * The linked ely.by account. The password is used once to obtain an account.ely.by refresh token
 * (login with rememberMe); only that token is persisted, through [TokenStore].
 */
object ElyAccount {
    /** Where the refresh token lives; each platform sets this at startup. */
    @JvmStatic
    var store: TokenStore = TokenStore.None
        set(value) {
            field = value
            linked = null
        }

    /** Cached so per-frame callers don't hit the keyring; reset on link/unlink. */
    @Volatile
    private var linked: Boolean? = null

    /** True when a refresh token is stored. */
    val isLinked: Boolean get() = linked ?: (store.load() != null).also { linked = it }

    private var access: AccountsApi.AccessToken? = null
    private var session: SiteSession? = null
    private var lastFailure = 0L

    private fun accounts() = AccountsApi(ConfigManager.config.elyby.accountsUrl)

    /**
     * Logs in with [password] (and [totp] when 2FA is on), stores the refresh token, forgets the password.
     * Blocking; call off the render/server thread.
     */
    @Synchronized
    fun link(username: String, password: String, totp: String?): LinkResult {
        val login = username.trim()
        if (login.isEmpty()) return LinkResult.Failure("Enter your Ely.by username or e-mail")
        val outcome = try {
            accounts().login(login, password, totp?.filterNot(Char::isWhitespace))
        } catch (e: Exception) {
            ElyHttp.LOGGER.warn("Ely.by login request failed", e)
            return LinkResult.Failure("Could not reach account.ely.by: ${e.message ?: e.javaClass.simpleName}")
        }
        return when (outcome) {
            is AccountsApi.LoginOutcome.TotpRequired -> LinkResult.TotpRequired
            is AccountsApi.LoginOutcome.Failure -> LinkResult.Failure(outcome.message)
            is AccountsApi.LoginOutcome.Success -> {
                session = null
                lastFailure = 0
                access = outcome.access
                try {
                    store.save(outcome.refreshToken)
                } catch (e: Exception) {
                    ElyHttp.LOGGER.warn("Could not store the Ely.by refresh token", e)
                    return LinkResult.Failure("Logged in, but the token could not be saved: ${e.message}")
                }
                linked = true
                rememberUsername(login)
                LinkResult.Success
            }
        }
    }

    @Synchronized
    fun unlink() {
        val refreshToken = store.load()
        val token = access
        store.clear()
        linked = false
        access = null
        session = null
        rememberUsername("")
        if (refreshToken == null) return
        // Revoke the account.ely.by session too; best effort, never blocks the caller
        Thread({
            try {
                val api = accounts()
                api.logout(token?.takeIf { it.isFresh }?.token ?: api.refresh(refreshToken).token)
            } catch (e: Exception) {
                ElyHttp.LOGGER.debug("Ely.by logout failed", e)
            }
        }, "NoAntiFeatures ely.by logout").apply { isDaemon = true }.start()
    }

    /** Authenticated site client, or null when not linked or the session can't be established. Blocking. */
    @Synchronized
    fun site(): ElySite? {
        session?.let { return it }
        if (!isLinked) return null
        // Don't hammer the site when it is down: one attempt per minute
        if (System.currentTimeMillis() - lastFailure < 60_000) return null
        val config = ConfigManager.config.elyby
        val created = SiteSession(config.siteUrl, AccountsApi(config.accountsUrl), ::accessToken)
        return try {
            created.login()
            session = created
            created
        } catch (e: AccountsApi.RefreshTokenRevoked) {
            ElyHttp.LOGGER.warn("The Ely.by session was revoked (logged out on account.ely.by); unlinking")
            unlink()
            null
        } catch (e: Exception) {
            ElyHttp.LOGGER.warn("Could not log in to the ely.by site", e)
            lastFailure = System.currentTimeMillis()
            null
        }
    }

    /** A valid account JWT, refreshed through the stored refresh token when needed. */
    @Synchronized
    internal fun accessToken(): String {
        access?.takeIf { it.isFresh }?.let { return it.token }
        val refreshToken = store.load() ?: throw IOException("No Ely.by account is linked")
        return accounts().refresh(refreshToken).also { access = it }.token
    }

    private fun rememberUsername(username: String) {
        val config = ConfigManager.config
        if (config.elyby.username == username) return
        config.elyby.username = username
        try {
            ConfigManager.save()
        } catch (e: Exception) {
            // Not initialised (tests) or read-only config: the username is informational only
        }
    }
}

sealed interface LinkResult {
    data object Success : LinkResult

    /** 2FA is enabled; call [ElyAccount.link] again with the code. */
    data object TotpRequired : LinkResult

    data class Failure(val message: String) : LinkResult
}

/** Persistence for the refresh token. */
interface TokenStore {
    fun load(): String?

    fun save(token: String)

    fun clear()

    data object None : TokenStore {
        override fun load(): String? = null

        override fun save(token: String) = Unit

        override fun clear() = Unit
    }
}
