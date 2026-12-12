package io.github.jpdagostin0.noantifeatures.elyby

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.long
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.obj
import io.github.jpdagostin0.noantifeatures.elyby.ElyHttp.string
import java.io.IOException
import java.net.URI

/**
 * Friends on the ely.by site. Reads use the public API (`/api/legacy/users/<id>/friends`);
 * changes need [ElyAccount.site].
 *
 * Site statuses: `online`/`offline` for friends, `wait` (we asked them) and `wait-accept` (they asked us);
 * pending requests are only listed to the owner, so the linked account's own list is read with its session.
 * Changes POST `userId=<id>` to `/api/legacy/friends/{add,confirm,delete}` like the site's friends page.
 */
object ElyFriends {
    private const val PAGE = 100

    /** Friends (and pending requests) of [nickname]. Blocking. */
    fun of(nickname: String): List<ElyFriend> = try {
        val site = ElyAccount.site()?.takeIf { it.nickname.equals(nickname, ignoreCase = true) }
        val id = site?.userId ?: ElyUsers.idOf(nickname)
        if (id == null) emptyList() else list(id, site)
    } catch (e: Exception) {
        ElyHttp.LOGGER.warn("Could not read the ely.by friends of {}", nickname, e)
        emptyList()
    }

    /**
     * The linked account's own list, pending requests included. Unlike [of] it throws (IOException)
     * when no account is linked or ely.by can't be reached, so callers can tell "no friends" from an error.
     */
    fun mine(): List<ElyFriend> {
        val site = ElyAccount.site() ?: throw IOException("No ely.by site session (not linked, or ely.by unreachable)")
        return list(site.userId, site)
    }

    /** Send or accept a request (accept when they already asked). Blocking; needs a linked account. */
    fun add(nickname: String): Boolean = change(nickname) { existing ->
        when (existing?.status) {
            null -> "add"
            FriendStatus.INCOMING -> "confirm"
            else -> null // already friends or already asked
        }
    }

    /** Remove a friend, decline or cancel a request. Blocking; needs a linked account. */
    fun remove(nickname: String): Boolean = change(nickname) { existing -> if (existing == null) null else "delete" }

    private fun change(nickname: String, action: (ElyFriend?) -> String?): Boolean = try {
        val site = ElyAccount.site()
        if (site == null) {
            false
        } else {
            val existing = list(site.userId, site).firstOrNull { it.nickname.equals(nickname, ignoreCase = true) }
            val verb = action(existing)
            val id = existing?.userId ?: ElyUsers.idOf(nickname)
            when {
                verb == null -> true
                id == null -> false
                else -> {
                    val response = site.send("POST", "/api/legacy/friends/$verb", SiteBody.Form(mapOf("userId" to id.toString())))
                    val json = ElyHttp.jsonObject(response.body)
                    val ok = response.status == 200 && json?.string("error")?.contains("success") == true
                    if (!ok) ElyHttp.LOGGER.warn("ely.by friends/{} {} failed: {}", verb, nickname, response.body)
                    ok
                }
            }
        }
    } catch (e: Exception) {
        ElyHttp.LOGGER.warn("ely.by friend change for {} failed", nickname, e)
        false
    }

    private fun list(userId: Long, site: ElySite?): List<ElyFriend> {
        val friends = mutableListOf<ElyFriend>()
        var offset = 0
        while (true) {
            val path = "/api/legacy/users/$userId/friends?limit=$PAGE&offset=$offset"
            val body = site?.send("GET", path)?.body ?: ElyHttp.get(siteUri(path)).body()
            val extra = ElyHttp.jsonObject(body)?.obj("extra")
                ?: if (offset == 0) throw IOException("Unexpected ely.by friends answer: ${body.take(200)}") else break
            val data = extra.get("data")?.takeIf { it.isJsonArray }?.asJsonArray ?: break
            for (element in data) {
                val entry = element.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                ElyUsers.remember(entry)
                friends += ElyFriend(entry.string("nickname") ?: continue, entry.long("id") ?: 0, status(entry.string("status")))
            }
            val total = extra.obj("paging")?.long("totalCount") ?: break
            offset += PAGE
            if (data.size() == 0 || offset >= total) break
        }
        return friends
    }

    private fun status(value: String?) = when (value) {
        "online" -> FriendStatus.ONLINE
        "wait" -> FriendStatus.OUTGOING
        "wait-accept" -> FriendStatus.INCOMING
        else -> FriendStatus.OFFLINE
    }

    private fun siteUri(path: String) = URI(ConfigManager.config.elyby.siteUrl.trimEnd('/') + path)
}

data class ElyFriend(val nickname: String, val userId: Long, val status: FriendStatus)

enum class FriendStatus {
    ONLINE,
    OFFLINE,

    /** We sent the request; waiting for them. */
    OUTGOING,

    /** They sent the request; waiting for us. */
    INCOMING,
}
