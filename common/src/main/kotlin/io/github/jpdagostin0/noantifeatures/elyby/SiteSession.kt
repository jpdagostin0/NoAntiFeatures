package io.github.jpdagostin0.noantifeatures.elyby

import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.long
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.string
import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.URI
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID

/**
 * Cookie session on the ely.by site, logged in the way the site's own "Log in" button does it:
 * `/authorization/login` redirects to the account.ely.by OAuth client "ely"; we approve that request
 * with the account JWT and follow the redirect back to `/authorization/oauth?code=...`.
 * The site's `/api/legacy/...` endpoints need no CSRF token (its jQuery client sends only the cookies).
 */
internal class SiteSession(
    siteUrl: String,
    private val accounts: AccountsApi,
    private val accessToken: () -> String,
) : ElySite {
    private val base = URI(siteUrl.trimEnd('/') + "/")
    private val cookies = CookieManager(null, CookiePolicy.ACCEPT_ALL)
    private val http = ElyHttp.client(cookies)

    @Volatile
    override var nickname: String = ""
        private set

    @Volatile
    override var userId: Long = 0
        private set

    /** (Re)establishes the cookie session; throws when the site doesn't end up logged in. */
    @Synchronized
    fun login() {
        cookies.cookieStore.removeAll()
        val start = raw("GET", resolve("/authorization/login"), null)
        val authorize = start.headers().firstValue("location").orElse(null)?.let(base::resolve)
            ?: throw IOException("ely.by /authorization/login did not redirect (HTTP ${start.statusCode()})")

        val params = LinkedHashMap(ElyHttp.query(authorize))
        // account.ely.by/oauth2/v1/<client>: the frontend takes client_id from the path and splits scopes on spaces
        params.putIfAbsent("client_id", authorize.path.trimEnd('/').substringAfterLast('/'))
        params["scope"]?.let { params["scope"] = it.replace(',', ' ') }

        var next: URI? = accounts.completeOauth(accessToken(), params)
        var hops = 0
        while (next != null && hops++ < 8) {
            val response = raw("GET", next, null)
            val location = response.headers().firstValue("location").orElse(null)
            next = if (ElyHttp.isRedirect(response.statusCode()) && location != null) next.resolve(location) else null
            if (next != null && next.host != base.host) break
        }

        readIdentity()
        if (userId == 0L) throw IOException("ely.by did not accept the account login")
        ElyHttp.LOGGER.info("Logged in to {} as {} (u{})", base, nickname, userId)
    }

    /** Every site page embeds `alight.service.currentUser = {...};` (id 0 = guest). */
    private fun readIdentity() {
        val page = raw("GET", base, null).body()
        val user = CURRENT_USER.find(page)?.groupValues?.get(1)?.let(ElyHttp::jsonObject)
        userId = user?.long("id") ?: 0
        nickname = user?.string("nickname").orEmpty()
    }

    override fun send(method: String, path: String, body: SiteBody?): SiteResponse {
        val uri = resolve(path)
        var response = raw(method, uri, body)
        if (isLoggedOut(response)) {
            ElyHttp.LOGGER.info("ely.by session expired, logging in again")
            login()
            response = raw(method, uri, body)
        }
        return SiteResponse(response.statusCode(), response.body(), response.headers().map())
    }

    private fun resolve(path: String): URI = base.resolve(path.removePrefix("/"))

    private fun isLoggedOut(response: HttpResponse<String>): Boolean {
        val status = response.statusCode()
        if (status == 401 || status == 403) return true
        if (ElyHttp.isRedirect(status)) {
            return response.headers().firstValue("location").orElse("").contains("/authorization/login")
        }
        return ElyHttp.jsonObject(response.body())?.string("error") == "error_login"
    }

    private fun raw(method: String, uri: URI, body: SiteBody?): HttpResponse<String> {
        val builder = ElyHttp.request(uri)
        // What the site's jQuery client sends to /api; pages answer XHRs with a JSON fragment instead of HTML
        if (uri.path.startsWith("/api/")) {
            builder.header("X-Requested-With", "XMLHttpRequest").header("Accept", "application/json")
        }
        val publisher = when (body) {
            null -> HttpRequest.BodyPublishers.noBody()
            is SiteBody.Form -> {
                builder.header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                HttpRequest.BodyPublishers.ofString(ElyHttp.form(body.fields), UTF_8)
            }
            is SiteBody.Multipart -> {
                val boundary = "----NoAntiFeatures" + UUID.randomUUID().toString().replace("-", "")
                builder.header("Content-Type", "multipart/form-data; boundary=$boundary")
                HttpRequest.BodyPublishers.ofByteArray(multipart(boundary, body))
            }
        }
        return ElyHttp.send(http, builder.method(method.uppercase(), publisher).build())
    }

    private fun multipart(boundary: String, body: SiteBody.Multipart): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        fun line(text: String = "") = out.write((text + "\r\n").toByteArray(UTF_8))
        for ((name, value) in body.fields) {
            line("--$boundary")
            line("Content-Disposition: form-data; name=\"${quote(name)}\"")
            line()
            line(value)
        }
        for (file in body.files) {
            line("--$boundary")
            line("Content-Disposition: form-data; name=\"${quote(file.field)}\"; filename=\"${quote(file.filename)}\"")
            line("Content-Type: ${file.contentType}")
            line()
            out.write(file.bytes)
            line()
        }
        line("--$boundary--")
        return out.toByteArray()
    }

    private fun quote(value: String) = value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "")

    private companion object {
        val CURRENT_USER = Regex("""alight\.service\.currentUser\s*=\s*(\{.*?\});\s*$""", RegexOption.MULTILINE)
    }
}
