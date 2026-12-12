package io.github.jpdagostin0.noantifeatures.elyby

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.long
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.string
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * Nickname -> ely.by site user id. The site has no JSON lookup by nickname: the user search
 * (`/api/legacy/search?term=`, at least 3 characters, 5 hits) gives the profile href, which is
 * `/u<id>` unless the user picked a custom address; then the profile page carries `wallId = <id>`.
 */
internal object ElyUsers {
    private val ids = ConcurrentHashMap<String, Long>()

    private fun site() = URI(ConfigManager.config.elyby.siteUrl.trimEnd('/') + "/")

    fun remember(nickname: String, id: Long) {
        if (id > 0) ids[nickname.lowercase()] = id
    }

    fun idOf(nickname: String): Long? {
        ids[nickname.lowercase()]?.let { return it }
        if (nickname.length < 3) return null
        val search = ElyHttp.get(site().resolve("api/legacy/search?term=" + ElyHttp.encode(nickname)))
        val hits = ElyHttp.json(search.body())?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        val href = hits.asSequence()
            .filter { it.isJsonObject }
            .map { it.asJsonObject }
            .firstOrNull { it.string("nickname").equals(nickname, ignoreCase = true) }
            ?.string("href") ?: return null

        val id = PROFILE_ID.matchEntire(href)?.groupValues?.get(1)?.toLongOrNull()
            ?: profileId(href)
            ?: return null
        remember(nickname, id)
        return id
    }

    private fun profileId(href: String): Long? {
        val page = ElyHttp.get(site().resolve(href.removePrefix("/")))
        if (page.statusCode() != 200) return null
        return WALL_ID.find(page.body())?.groupValues?.get(1)?.toLongOrNull()
    }

    /** Fills the cache from a friends-list entry. */
    fun remember(entry: com.google.gson.JsonObject) {
        val nickname = entry.string("nickname") ?: return
        remember(nickname, entry.long("id") ?: return)
    }

    private val PROFILE_ID = Regex("""/u(\d+)""")
    private val WALL_ID = Regex("""wallId\s*=\s*(\d+)""")
}
