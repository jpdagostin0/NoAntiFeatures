package io.github.jpdagostin0.noantifeatures.advert

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI
import java.util.UUID

/**
 * The Realms API as the vanilla client sees it, answered locally from discovered [Advert]s.
 * Responses are the JSON the Realms service would send, so the game's own parsers turn them into
 * RealmsServer etc. on every version (fields a version doesn't know are ignored).
 * Advertised servers get negative ids, which real Realms never uses.
 */
object RealmsJson {
    private val NIL_UUID = UUID(0, 0).toString()

    /** Stable id for an advertised server. */
    fun idFor(advert: Advert): Long {
        var hash = -0x340d631b7bdddcdbL // FNV-1a 64
        for (c in advert.key) {
            hash = hash xor c.code.toLong()
            hash *= 0x100000001b3L
        }
        return -1L - (hash and 0x3FFFFFFFFFFFL)
    }

    fun isAdvertId(id: Long) = id < 0

    /** Realms path without the leading slash or query: `worlds/v1/-5/join/pc`. */
    fun pathOf(url: String): String = try {
        URI(url).path.orEmpty().trim('/')
    } catch (_: Exception) {
        url.substringAfter("://").substringAfter('/').substringBefore('?').trim('/')
    }

    /** The server id a per-server path refers to (`worlds/<id>`, `worlds/v1/<id>/join/pc`, `invites/<id>`...). */
    fun idInPath(path: String): Long? = path.split('/').drop(1).firstNotNullOfOrNull { it.toLongOrNull() }

    fun server(advert: Advert, clientVersion: String, ownerUuid: String? = null): JsonObject = JsonObject().apply {
        addProperty("id", idFor(advert))
        addProperty("remoteSubscriptionId", "noantifeatures-" + idFor(advert))
        addProperty("name", advert.name)
        val description = advert.motd.ifBlank { advert.hostAndPort }
        addProperty("motd", if (advert.version == clientVersion) description else "$description (${advert.version})")
        addProperty("state", "OPEN")
        addProperty("owner", advert.owner)
        addProperty("ownerUUID", ownerUuid ?: NIL_UUID)
        add("players", JsonArray())
        addProperty("daysLeft", 30)
        addProperty("expired", false)
        addProperty("expiredTrial", false)
        addProperty("worldType", "NORMAL")
        addProperty("activeSlot", 1)
        addProperty("minigameId", -1)
        addProperty("activeVersion", advert.version)
        addProperty("compatibility", if (advert.version == clientVersion) "COMPATIBLE" else "UNVERIFIABLE")
    }

    fun serverList(adverts: List<Advert>, clientVersion: String): String =
        JsonObject().apply { add("servers", JsonArray().apply { adverts.forEach { add(server(it, clientVersion)) } }) }.toString()

    /** Appends [adverts] to a real `worlds` response; [json] unchanged when it can't be parsed. */
    fun mergeServerList(json: String, adverts: List<Advert>, clientVersion: String): String = try {
        val root = JsonParser.parseString(json).asJsonObject
        val servers = root.get("servers")?.takeIf { it.isJsonArray }?.asJsonArray ?: JsonArray().also { root.add("servers", it) }
        adverts.forEach { servers.add(server(it, clientVersion)) }
        root.toString()
    } catch (_: Exception) {
        json
    }

    fun join(advert: Advert): String = JsonObject().apply {
        addProperty("address", advert.hostAndPort)
        add("resourcePackUrl", JsonNull.INSTANCE)
        add("resourcePackHash", JsonNull.INSTANCE)
        add("sessionRegionData", JsonNull.INSTANCE)
    }.toString()

    /**
     * Local answer for a Realms request when the real service must not be contacted, or null when the
     * request is something the advertised servers can't do (callers then fail it like an HTTP error).
     */
    fun answer(path: String, adverts: List<Advert>, clientVersion: String): String? {
        val byId = { id: Long? -> adverts.firstOrNull { idFor(it) == id } }
        return when {
            path == "worlds" || path == "worlds/listUserWorldsOfType/any" -> serverList(adverts, clientVersion)
            path == "worlds/listPrereleaseEligibleWorlds" -> """{"servers":[]}"""
            path.startsWith("worlds/v1/") && path.endsWith("/join/pc") -> byId(idInPath(path))?.let(::join)
            path.matches(Regex("""worlds/-\d+""")) -> byId(idInPath(path))?.let { server(it, clientVersion).toString() }
            path == "mco/client/compatible" -> "COMPATIBLE"
            path == "mco/available" -> "true"
            path == "mco/stageAvailable" -> "false"
            path == "mco/tos/agreed" -> ""
            path == "mco/v1/news" -> "{}"
            path == "trial" -> "false"
            path == "invites/count/pending" -> "0"
            path == "invites/pending" -> """{"invites":[]}"""
            path.matches(Regex("""invites/-\d+""")) -> "" // "leave" on an advertised server
            path == "activities/liveplayerlist" -> """{"lists":[]}"""
            path == "notifications" -> """{"notifications":[]}"""
            path == "notifications/seen" || path == "notifications/dismiss" -> ""
            path == "feature/v1" -> "[]"
            path == "regions/preferredRegions" -> """{"regionDataList":[]}"""
            path == "regions/ping/stat" -> ""
            else -> null
        }
    }
}
