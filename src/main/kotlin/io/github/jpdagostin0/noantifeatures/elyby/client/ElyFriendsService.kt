package io.github.jpdagostin0.noantifeatures.elyby.client

//? if >=26.2 {
import com.mojang.authlib.services.FriendsService
import com.mojang.authlib.services.FriendsService.ResultCode
import com.mojang.authlib.services.response.FriendData
import com.mojang.authlib.services.response.FriendDto
import com.mojang.authlib.services.response.PresenceResponse
import com.mojang.authlib.services.response.PresenceStatus
import com.mojang.authlib.services.response.PresenceStatusDto
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.ElyFriend
import io.github.jpdagostin0.noantifeatures.elyby.ElyFriends
import io.github.jpdagostin0.noantifeatures.elyby.ElyProfiles
import io.github.jpdagostin0.noantifeatures.elyby.FriendStatus
import java.time.Duration
import java.time.Instant
import java.util.Optional
import java.util.UUID
import java.util.function.Consumer

/**
 * The vanilla Friends List (26.2+) backed by the linked account's ely.by site friends.
 * Ely.by friends are site users; their Minecraft profile ids come from the Ely.by authserver.
 * Presence is the site's online/offline flag (Ely.by has no in-game presence; ours isn't published).
 * Plugged in through FriendsServices.elyby (see docs/STATUS.md, elyby section).
 */
object ElyFriendsService : FriendsService {
    private val NO_ID = UUID(0, 0)

    @Volatile
    private var latest: List<Entry> = emptyList()

    private class Entry(val friend: ElyFriend, val id: UUID)

    override fun getFriendData(friendData: Consumer<FriendData>): ResultCode {
        if (!ElyAccount.isLinked) return ResultCode.UNAUTHORIZED
        val friends = try {
            ElyFriends.mine()
        } catch (e: Exception) {
            NoAntiFeatures.LOGGER.warn("Could not load the Ely.by friends list: {}", e.toString())
            return ResultCode.CONNECTION_ISSUE
        }
        val ids = try {
            ElyProfiles.idsOf(friends.map { it.nickname })
        } catch (e: Exception) {
            NoAntiFeatures.LOGGER.warn("Could not resolve Ely.by profiles: {}", e.toString())
            return ResultCode.CONNECTION_ISSUE
        }
        // Site users without a Minecraft profile can't appear in the game's list
        val entries = friends.mapNotNull { friend -> ids[friend.nickname.lowercase()]?.let { Entry(friend, it) } }
        latest = entries
        fun dtos(vararg statuses: FriendStatus) =
            entries.filter { it.friend.status in statuses }.map { FriendDto(it.id, it.friend.nickname) }
        friendData.accept(
            FriendData(
                dtos(FriendStatus.ONLINE, FriendStatus.OFFLINE),
                dtos(FriendStatus.INCOMING),
                dtos(FriendStatus.OUTGOING),
            ),
        )
        return ResultCode.SUCCESS
    }

    override fun removeFriend(id: UUID): ResultCode = byId(id) { ElyFriends.remove(it) }

    override fun acceptIncomingFriendRequest(id: UUID): ResultCode = byId(id) { ElyFriends.add(it) }

    override fun declineIncomingFriendRequest(id: UUID): ResultCode = byId(id) { ElyFriends.remove(it) }

    override fun revokeOutgoingFriendRequest(id: UUID): ResultCode = byId(id) { ElyFriends.remove(it) }

    override fun sendFriendRequest(id: UUID): ResultCode = byId(id) { ElyFriends.add(it) }

    override fun sendFriendRequest(name: String): ResultCode {
        if (!ElyAccount.isLinked) return ResultCode.UNAUTHORIZED
        return try {
            if (ElyProfiles.idOf(name) == null) ResultCode.UNKNOWN_PROFILE
            else if (ElyFriends.add(name)) ResultCode.SUCCESS
            else ResultCode.ERROR
        } catch (e: Exception) {
            ResultCode.CONNECTION_ISSUE
        }
    }

    /** Ely.by has no such settings; the game keeps them locally. */
    override fun updateFriendSettings(enabled: Boolean, acceptInvites: Boolean): ResultCode = ResultCode.SUCCESS

    /** Our own [status] isn't published anywhere; friends' presence is the site online flag from the last list update. */
    override fun presence(status: String): PresenceResponse {
        val now = Instant.now()
        return PresenceResponse(
            latest.filter { it.friend.status == FriendStatus.ONLINE || it.friend.status == FriendStatus.OFFLINE }.map {
                PresenceStatusDto(it.id, NO_ID, if (it.friend.status == FriendStatus.ONLINE) PresenceStatus.ONLINE else PresenceStatus.OFFLINE, now)
            },
        )
    }

    override fun getFriendsPollInterval(): Optional<Duration> = Optional.of(Duration.ofMinutes(1))

    override fun getPresencePollInterval(): Optional<Duration> = Optional.of(Duration.ofMinutes(1))

    private fun byId(id: UUID, action: (String) -> Boolean): ResultCode {
        if (!ElyAccount.isLinked) return ResultCode.UNAUTHORIZED
        return try {
            val name = latest.firstOrNull { it.id == id }?.friend?.nickname ?: ElyProfiles.nameOf(id)
                ?: return ResultCode.UNKNOWN_PROFILE
            if (action(name)) ResultCode.SUCCESS else ResultCode.ERROR
        } catch (e: Exception) {
            ResultCode.CONNECTION_ISSUE
        }
    }
}
//?}
