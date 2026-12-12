package io.github.jpdagostin0.noantifeatures.advert

import com.google.gson.JsonParser
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/** One skin in the ely.by catalog. [md5] is the file's MD5: ely.by stores uploads byte for byte under it. */
data class SkinEntry(val id: Long, val url: String, val md5: String?, val slim: Boolean)

/**
 * Public, unauthenticated reads of the ely.by skin catalog (`GET /api/legacy/skins`, the JSON the
 * site's own "load more" uses; `uploader` filters by nickname, case-insensitively).
 */
object SkinCatalog {
    private const val MAX_PAGES = 5
    private val MD5_FILE = Regex("""/([0-9a-fA-F]{32})\.png(?:$|\?)""")

    private val http: HttpClient by lazy {
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build()
    }

    private val siteUrl get() = ConfigManager.config.elyby.siteUrl.trimEnd('/')

    /** Every skin [nickname] uploaded (newest pages first, capped). Blocking. */
    fun uploads(nickname: String): List<SkinEntry> {
        val result = mutableListOf<SkinEntry>()
        var page = 1
        while (page <= MAX_PAGES) {
            val query = "uploader=" + URLEncoder.encode(nickname, StandardCharsets.UTF_8) + "&sort=time&page=$page"
            val (entries, last) = parsePage(get("$siteUrl/api/legacy/skins?$query"))
            result += entries
            if (entries.isEmpty() || page >= last) break
            page++
        }
        return result
    }

    fun download(url: String): ByteArray {
        val request = request(url).GET().build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofByteArray())
        if (response.statusCode() != 200) throw java.io.IOException("HTTP ${response.statusCode()} for $url")
        return response.body()
    }

    /** One page of the listing: its entries and the last page number. */
    fun parsePage(json: String): Pair<List<SkinEntry>, Int> {
        val root = JsonParser.parseString(json).asJsonObject
        val entries = root.getAsJsonArray("items")?.map { element ->
            val item = element.asJsonObject
            val url = item.get("skin_url").asString
            SkinEntry(
                id = item.get("id").asLong,
                url = url,
                md5 = md5Of(url),
                slim = item.get("is_slim")?.takeIf { !it.isJsonNull }?.asBoolean ?: false,
            )
        }.orEmpty()
        val last = root.get("last")?.takeIf { !it.isJsonNull }?.asInt ?: 1
        return entries to last
    }

    fun md5Of(url: String): String? = MD5_FILE.find(url)?.groupValues?.get(1)?.lowercase()

    private fun get(url: String): String {
        val request = request(url).header("Accept", "application/json").header("X-Requested-With", "XMLHttpRequest").GET().build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw java.io.IOException("HTTP ${response.statusCode()} for $url")
        return response.body()
    }

    private fun request(url: String) = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("User-Agent", "NoAntiFeatures")
}
