package io.github.jpdagostin0.noantifeatures.elyby

/**
 * The linked ely.by account. The password is used once to obtain an account.ely.by refresh token
 * (login with rememberMe); only that token is persisted, through [TokenStore].
 */
object ElyAccount {
    /** Where the refresh token lives; each platform sets this at startup. */
    @JvmStatic
    var store: TokenStore = TokenStore.None

    /** True when a refresh token is stored. */
    val isLinked: Boolean get() = store.load() != null

    /**
     * Logs in with [password] (and [totp] when 2FA is on), stores the refresh token, forgets the password.
     * Blocking; call off the render/server thread.
     */
    fun link(username: String, password: String, totp: String?): LinkResult =
        throw UnsupportedOperationException("TODO(elyby)")

    fun unlink(): Unit = throw UnsupportedOperationException("TODO(elyby)")

    /** Authenticated site client, or null when not linked or the session can't be established. Blocking. */
    fun site(): ElySite? = throw UnsupportedOperationException("TODO(elyby)")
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
