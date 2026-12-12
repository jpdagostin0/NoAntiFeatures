package io.github.jpdagostin0.noantifeatures.elyby

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.net.CookieHandler
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration

/** Shared HTTP plumbing for account.ely.by and ely.by. Redirects are followed by hand (cookies, OAuth). */
internal object ElyHttp {
    const val USER_AGENT = "NoAntiFeatures (+https://github.com/jpdagostin0/NoAntiFeatures)"

    val LOGGER: Logger = LoggerFactory.getLogger("noantifeatures/elyby")

    private val timeout: Duration = Duration.ofSeconds(20)

    /** Cookie-less client for the accounts API and public site reads. */
    val plain: HttpClient by lazy { client(null) }

    fun client(cookies: CookieHandler?): HttpClient = HttpClient.newBuilder()
        .connectTimeout(timeout)
        .followRedirects(HttpClient.Redirect.NEVER)
        .apply { if (cookies != null) cookieHandler(cookies) }
        .build()

    fun request(uri: URI): HttpRequest.Builder = HttpRequest.newBuilder(uri)
        .timeout(timeout)
        .header("User-Agent", USER_AGENT)

    fun send(client: HttpClient, request: HttpRequest): HttpResponse<String> =
        client.send(request, HttpResponse.BodyHandlers.ofString(UTF_8))

    fun get(uri: URI, client: HttpClient = plain): HttpResponse<String> = send(client, request(uri).GET().build())

    fun postForm(uri: URI, fields: Map<String, String>, bearer: String? = null): HttpResponse<String> {
        val builder = request(uri)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(form(fields), UTF_8))
        if (bearer != null) builder.header("Authorization", "Bearer $bearer")
        return send(plain, builder.build())
    }

    fun form(fields: Map<String, String>): String =
        fields.entries.joinToString("&") { (key, value) -> encode(key) + "=" + encode(value) }

    fun encode(value: String): String = URLEncoder.encode(value, UTF_8)

    /** Decoded query parameters of [uri] (last value wins). */
    fun query(uri: URI): Map<String, String> {
        val raw = uri.rawQuery ?: return emptyMap()
        return raw.split('&').filter { it.isNotEmpty() }.associate { part ->
            val key = part.substringBefore('=')
            val value = if ('=' in part) part.substringAfter('=') else ""
            URLDecoder.decode(key, UTF_8) to URLDecoder.decode(value, UTF_8)
        }
    }

    fun json(body: String): JsonElement? = try {
        JsonParser.parseString(body)
    } catch (e: RuntimeException) {
        null
    }

    fun jsonObject(body: String): JsonObject? = json(body)?.takeIf { it.isJsonObject }?.asJsonObject

    fun JsonObject.string(key: String): String? = get(key)?.takeIf { it.isJsonPrimitive }?.asString

    fun JsonObject.long(key: String): Long? = get(key)?.takeIf { it.isJsonPrimitive }?.asString?.toLongOrNull()

    fun JsonObject.obj(key: String): JsonObject? = get(key)?.takeIf { it.isJsonObject }?.asJsonObject

    fun isRedirect(status: Int) = status in 300..399
}
