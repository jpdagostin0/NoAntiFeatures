package io.github.jpdagostin0.noantifeatures.realms

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import java.util.UUID

/**
 * The `noantifeatures` block servers add to their status response (server_realm_info), and its
 * reading on the client. Servers without it still list: name = the code, motd = their MOTD.
 */
object RealmStatus {
    const val KEY = "noantifeatures"

    /** Owner's Ely.by nickname once the advert publisher resolved it (servers only). */
    @JvmStatic
    @Volatile
    var knownOwner: String = ""

    /** The block a server adds, from `elyby.advertise` (name, motd, owner). */
    @JvmStatic
    fun block(): JsonObject {
        val config = ConfigManager.config.elyby.advertise
        val owner = config.owner.ifBlank { knownOwner }
        val realm = JsonObject().apply {
            val name = config.name.ifBlank { if (owner.isNotBlank()) "$owner's server" else "" }
            if (name.isNotBlank()) addProperty("name", name)
            if (config.motd.isNotBlank()) addProperty("motd", config.motd)
            if (owner.isNotBlank()) addProperty("owner", owner)
        }
        return JsonObject().apply {
            addProperty("version", 1)
            add("realm", realm)
        }
    }

    /** A Realms entry for a server joined with [code], from its status JSON. */
    fun entry(key: String, code: String, status: JsonObject, clientProtocol: Int): RealmEntry {
        val realm = status.getAsJsonObject(KEY)?.get("realm")?.takeIf { it.isJsonObject }?.asJsonObject
        val description = plainText(status.get("description")).lines().joinToString(" ") { it.trim() }.trim()
        val version = status.getAsJsonObject("version")
        val protocol = version?.get("protocol")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
        val online = status.getAsJsonObject("players")?.get("sample")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.let(::sampleIds).orEmpty()
        return RealmEntry(
            key = key,
            address = code,
            name = realm.string("name") ?: code,
            motd = realm.string("motd") ?: description,
            owner = realm.string("owner") ?: "",
            version = version?.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: "",
            compatible = protocol == clientProtocol,
            online = online,
        )
    }

    /** Text of a chat component (string, object with text/extra/translate, or array), formatting codes removed. */
    fun plainText(element: JsonElement?): String {
        val out = StringBuilder()
        fun walk(e: JsonElement?) {
            when {
                e == null || e.isJsonNull -> {}
                e.isJsonPrimitive -> out.append(e.asString)
                e.isJsonArray -> e.asJsonArray.forEach(::walk)
                e.isJsonObject -> {
                    val o = e.asJsonObject
                    o.get("text")?.let(::walk)
                    if (!o.has("text")) o.get("translate")?.let(::walk)
                    o.get("extra")?.let(::walk)
                }
            }
        }
        walk(element)
        return out.toString().replace(Regex("\u00a7."), "")
    }

    private fun sampleIds(sample: JsonArray): List<UUID> = sample.mapNotNull { player ->
        val id = player.takeIf { it.isJsonObject }?.asJsonObject?.get("id")?.takeIf { it.isJsonPrimitive }?.asString
        // Servers fill the sample with fake lines (all-zero ids) for MOTD tricks; skip those
        id?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.takeIf { it.mostSignificantBits != 0L || it.leastSignificantBits != 0L }
    }

    private fun JsonObject?.string(key: String): String? =
        this?.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
}
