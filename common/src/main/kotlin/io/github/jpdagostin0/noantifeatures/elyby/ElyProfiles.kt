package io.github.jpdagostin0.noantifeatures.elyby

import com.google.gson.JsonArray
import com.google.gson.JsonPrimitive
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.string
import java.net.URI
import java.net.http.HttpRequest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Minecraft profile ids of Ely.by players, from the Mojang-compatible authserver API
 * (`POST /api/profiles/minecraft` with names, `GET /session/profile/<uuid>`). Cached for the session.
 */
object ElyProfiles {
    private const val BATCH = 100
    private val ids = ConcurrentHashMap<String, UUID>()
    private val names = ConcurrentHashMap<UUID, String>()

    private fun base() = ConfigManager.config.elyby.authserverUrl.trimEnd('/')

    /** Lower-cased name -> profile id for every [nicknames] entry that has a profile. Blocking. */
    @JvmStatic
    fun idsOf(nicknames: Collection<String>): Map<String, UUID> {
        val missing = nicknames.map { it.lowercase() }.distinct().filter { !ids.containsKey(it) }
        for (batch in missing.chunked(BATCH)) {
            val body = JsonArray().apply { batch.forEach { add(JsonPrimitive(it)) } }.toString()
            val request = ElyHttp.request(URI(base() + "/api/profiles/minecraft"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build()
            val response = ElyHttp.send(ElyHttp.plain, request)
            val array = ElyHttp.json(response.body())?.takeIf { it.isJsonArray }?.asJsonArray ?: continue
            for (element in array) {
                val profile = element.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val id = profile.string("id")?.let(::parseUuid) ?: continue
                remember(profile.string("name") ?: continue, id)
            }
        }
        return nicknames.mapNotNull { name -> ids[name.lowercase()]?.let { name.lowercase() to it } }.toMap()
    }

    @JvmStatic
    fun idOf(nickname: String): UUID? = idsOf(listOf(nickname))[nickname.lowercase()]

    /** Current name of profile [id], or null when Ely.by doesn't know it. Blocking. */
    @JvmStatic
    fun nameOf(id: UUID): String? {
        names[id]?.let { return it }
        val response = ElyHttp.get(URI(base() + "/session/profile/" + id.toString().replace("-", "")))
        if (response.statusCode() != 200) return null
        val name = ElyHttp.jsonObject(response.body())?.string("name") ?: return null
        remember(name, id)
        return name
    }

    private fun remember(name: String, id: UUID) {
        ids[name.lowercase()] = id
        names[id] = name
    }

    private fun parseUuid(raw: String): UUID? = try {
        if ('-' in raw) {
            UUID.fromString(raw)
        } else {
            UUID(java.lang.Long.parseUnsignedLong(raw.substring(0, 16), 16), java.lang.Long.parseUnsignedLong(raw.substring(16), 16))
        }
    } catch (e: RuntimeException) {
        null
    }
}
