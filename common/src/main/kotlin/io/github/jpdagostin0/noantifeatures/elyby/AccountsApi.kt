package io.github.jpdagostin0.noantifeatures.elyby

import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.long
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.obj
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.string
import java.io.IOException
import java.net.URI

/**
 * account.ely.by API calls (`/api/authentication/...`, `/api/oauth2/v1/complete`), as used by the
 * account.ely.by web frontend. Bodies are form-encoded; answers are JSON.
 */
internal class AccountsApi(baseUrl: String) {
    private val base = baseUrl.trimEnd('/')

    sealed interface LoginOutcome {
        class Success(val refreshToken: String, val access: AccessToken?) : LoginOutcome

        data object TotpRequired : LoginOutcome

        class Failure(val message: String) : LoginOutcome
    }

    class AccessToken(val token: String, private val expiresAt: Long) {
        /** Refresh a minute early so a token never expires in flight. */
        val isFresh: Boolean get() = System.currentTimeMillis() < expiresAt - 60_000
    }

    /** The refresh token was revoked (logged out from account.ely.by) or never existed. */
    class RefreshTokenRevoked : IOException("ely.by refresh token is no longer valid")

    fun login(login: String, password: String, totp: String?): LoginOutcome {
        val fields = linkedMapOf("login" to login, "password" to password, "rememberMe" to "1")
        if (!totp.isNullOrEmpty()) fields["totp"] = totp
        val response = ElyHttp.postForm(URI("$base/api/authentication/login"), fields)
        val json = ElyHttp.jsonObject(response.body())
            ?: return LoginOutcome.Failure("account.ely.by answered HTTP ${response.statusCode()}")
        if (json.get("success")?.asBoolean == true) {
            val refresh = json.string("refresh_token")
                ?: return LoginOutcome.Failure("account.ely.by did not return a refresh token")
            return LoginOutcome.Success(refresh, accessToken(json))
        }
        val errors = json.obj("errors")
        if (errors?.string("totp") == "error.totp_required") return LoginOutcome.TotpRequired
        val code = errors?.entrySet()?.firstOrNull()?.value?.takeIf { it.isJsonPrimitive }?.asString
        return LoginOutcome.Failure(describe(code ?: "HTTP ${response.statusCode()}"))
    }

    /** Exchanges the refresh token for a short-lived JWT. */
    fun refresh(refreshToken: String): AccessToken {
        val response = ElyHttp.postForm(URI("$base/api/authentication/refresh-token"), mapOf("refresh_token" to refreshToken))
        val json = ElyHttp.jsonObject(response.body())
            ?: throw IOException("account.ely.by answered HTTP ${response.statusCode()} to refresh-token")
        if (json.get("success")?.asBoolean == true) {
            return accessToken(json) ?: throw IOException("account.ely.by did not return an access token")
        }
        val error = json.obj("errors")?.string("refresh_token")
        if (error == "error.refresh_token_not_exist" || error == "error.refresh_token_required") throw RefreshTokenRevoked()
        throw IOException("account.ely.by refused the refresh token: ${json.obj("errors") ?: response.body()}")
    }

    /** Revokes the session behind [accessToken] (the refresh token stops working). */
    fun logout(accessToken: String) {
        ElyHttp.postForm(URI("$base/api/authentication/logout"), emptyMap(), bearer = accessToken)
    }

    /**
     * Approves an OAuth authorization request (the query of `account.ely.by/oauth2/v1/<client>?...`)
     * as the account behind [accessToken] and returns the redirect URI carrying `code` and `state`.
     */
    fun completeOauth(accessToken: String, params: Map<String, String>): URI {
        val uri = URI("$base/api/oauth2/v1/complete?" + ElyHttp.form(params))
        var json = complete(uri, emptyMap(), accessToken)
        // First-party clients are auto-approved; anything else needs the "Accept" button
        if (json?.string("error") == "accept_required") json = complete(uri, mapOf("accept" to "1"), accessToken)
        val redirect = json?.string("redirectUri")
        if (json?.get("success")?.asBoolean != true || redirect == null) {
            throw IOException("account.ely.by refused the ely.by site login: $json")
        }
        return URI(redirect)
    }

    private fun complete(uri: URI, body: Map<String, String>, accessToken: String) =
        ElyHttp.jsonObject(ElyHttp.postForm(uri, body, bearer = accessToken).body())

    private fun accessToken(json: com.google.gson.JsonObject): AccessToken? {
        val token = json.string("access_token") ?: return null
        val expiresIn = json.long("expires_in") ?: 300
        return AccessToken(token, System.currentTimeMillis() + expiresIn * 1000)
    }

    private fun describe(code: String): String = when (code) {
        "error.login_required" -> "Enter your Ely.by username or e-mail"
        "error.password_required" -> "Enter your password"
        "error.login_not_exist" -> "No Ely.by account with that username or e-mail"
        "error.password_incorrect" -> "Wrong password"
        "error.totp_incorrect" -> "Wrong 2FA code"
        "error.account_banned" -> "This Ely.by account is banned"
        "error.account_not_activated" -> "This Ely.by account is not activated yet (check your e-mail)"
        else -> "Ely.by login failed: $code"
    }
}
