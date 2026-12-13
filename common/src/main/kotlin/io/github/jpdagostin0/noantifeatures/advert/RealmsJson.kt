package io.github.jpdagostin0.noantifeatures.advert

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.jpdagostin0.noantifeatures.realms.RealmEntry
import java.net.URI
import java.util.UUID

/**
 * The Realms API as the vanilla client sees it, answered locally from [RealmEntry]s (Ely.by adverts
 * and servers joined by address). Responses are the JSON the Realms service would send, so the game's
 * own parsers turn them into RealmsServer etc. on every version (unknown fields are ignored).
 * Local servers get negative ids, which real Realms never uses.
 */
object RealmsJson {
    private val NIL_UUID = UUID(0, 0).toString()

    /** Stable id for a local server. */
    fun idFor(entry: RealmEntry): Long {
        var hash = -0x340d631b7bdddcdbL // FNV-1a 64
        for (c in entry.key) {
            hash = hash xor c.code.toLong()
            hash *= 0x100000001b3L
        }
        return -1L - (hash and 0x3FFFFFFFFFFFL)
    }

    fun isLocalId(id: Long) = id < 0

    /** Realms path without the leading slash or query: `worlds/v1/-5/join/pc`. */
    fun pathOf(url: String): String = try {
        URI(url).path.orEmpty().trim('/')
    } catch (_: Exception) {
        url.substringAfter("://").substringAfter('/').substringBefore('?').trim('/')
    }

    /** The server id a per-server path refers to (`worlds/<id>`, `worlds/v1/<id>/join/pc`, `invites/<id>`...). */
    fun idInPath(path: String): Long? = path.split('/').drop(1).firstNotNullOfOrNull { it.toLongOrNull() }

    /** The code of an invite-code redemption request, or null for other requests. */
    fun redeemedCode(url: String): String? =
        url.substringAfter("/invite/codes/use/", "").substringBefore('?').takeIf { it.isNotBlank() }

    fun server(entry: RealmEntry, clientVersion: String): JsonObject = JsonObject().apply {
        addProperty("id", idFor(entry))
        addProperty("remoteSubscriptionId", "noantifeatures-" + idFor(entry))
        addProperty("name", entry.name)
        val showVersion = !entry.compatible && entry.version.isNotBlank() && entry.version != clientVersion
        addProperty("motd", if (showVersion) "${entry.motd} (${entry.version})".trim() else entry.motd)
        addProperty("state", if (entry.open) "OPEN" else "CLOSED")
        addProperty("owner", entry.owner)
        addProperty("ownerUUID", NIL_UUID)
        add("players", JsonArray())
        addProperty("daysLeft", 30)
        addProperty("expired", false)
        addProperty("expiredTrial", false)
        addProperty("worldType", "NORMAL")
        addProperty("activeSlot", 1)
        addProperty("minigameId", -1)
        addProperty("activeVersion", entry.version.ifBlank { clientVersion })
        addProperty("compatibility", if (entry.compatible) "COMPATIBLE" else "UNVERIFIABLE")
    }

    fun serverList(entries: List<RealmEntry>, clientVersion: String): String =
        JsonObject().apply { add("servers", JsonArray().apply { entries.forEach { add(server(it, clientVersion)) } }) }.toString()

    /** Appends [entries] to a real `worlds` response; [json] unchanged when it can't be parsed. */
    fun mergeServerList(json: String, entries: List<RealmEntry>, clientVersion: String): String = try {
        val root = JsonParser.parseString(json).asJsonObject
        val servers = root.get("servers")?.takeIf { it.isJsonArray }?.asJsonArray ?: JsonArray().also { root.add("servers", it) }
        entries.forEach { servers.add(server(it, clientVersion)) }
        root.toString()
    } catch (_: Exception) {
        json
    }

    /** Online players per local server, in the `activities/liveplayerlist` format (player heads in the list). */
    fun livePlayers(entries: List<RealmEntry>): String = JsonObject().apply {
        add("lists", JsonArray().apply {
            entries.filter { it.online.isNotEmpty() }.forEach { entry ->
                add(JsonObject().apply {
                    addProperty("serverId", idFor(entry))
                    val players = JsonArray().apply {
                        entry.online.forEach { id -> add(JsonObject().apply { addProperty("playerId", id.toString()) }) }
                    }
                    addProperty("playerList", players.toString())
                })
            }
        })
    }.toString()

    fun join(entry: RealmEntry): String = JsonObject().apply {
        addProperty("address", entry.address)
        add("resourcePackUrl", JsonNull.INSTANCE)
        add("resourcePackHash", JsonNull.INSTANCE)
        add("sessionRegionData", JsonNull.INSTANCE)
    }.toString()

    /**
     * Local answer for a Realms request when the real service must not be contacted, or null when the
     * request is something local servers can't do (callers then fail it like an HTTP error).
     */
    fun answer(path: String, entries: List<RealmEntry>, clientVersion: String): String? {
        val byId = { id: Long? -> entries.firstOrNull { idFor(it) == id } }
        return when {
            path == "worlds" || path == "worlds/listUserWorldsOfType/any" -> serverList(entries, clientVersion)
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
            path.matches(Regex("""invites/-\d+""")) -> "" // "leave" on a local server
            path == "activities/liveplayerlist" -> livePlayers(entries)
            path == "notifications" -> """{"notifications":[]}"""
            path == "notifications/seen" || path == "notifications/dismiss" -> ""
            path == "feature/v1" -> "[]"
            path == "regions/preferredRegions" -> """{"regionDataList":[]}"""
            path == "regions/ping/stat" -> ""
            else -> null
        }
    }
}
