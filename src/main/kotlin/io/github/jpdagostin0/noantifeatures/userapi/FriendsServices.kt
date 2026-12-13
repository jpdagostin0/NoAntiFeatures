package io.github.jpdagostin0.noantifeatures.userapi

//? if >=26.2 {
import com.mojang.authlib.services.FriendsService
import com.mojang.authlib.services.FriendsService.ResultCode
import com.mojang.authlib.services.response.FriendData
import com.mojang.authlib.services.response.PresenceResponse
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.features.Features
import java.time.Duration
import java.util.Optional
import java.util.UUID
import java.util.function.Consumer

/**
 * The client's FriendsService (26.2+), chosen per call:
 * 1. elyby_friends active, [elyby] set, playing on an Ely.by account with the site account linked:
 *    the Ely.by-backed service (its friend ids are Ely.by profiles, meaningless on Mojang);
 * 2. [UserApiServices.stubbing] (third-party auth, elyby_stub_services): [StubFriendsService];
 * 3. otherwise Mojang's own service.
 */
object FriendsServices {
    /** Ely.by-backed implementation; set once at client startup by the elyby integration. */
    @JvmStatic
    @Volatile
    var elyby: FriendsService? = null

    @JvmStatic
    fun wrap(original: FriendsService): FriendsService =
        original as? SwitchingFriendsService ?: SwitchingFriendsService(original)

    /** The Ely.by friends list replaces Mojang's; UserApiServices.filter then enables the Friends UI. */
    @JvmStatic
    fun elyFriendsActive(): Boolean =
        elyby != null && Features.ELYBY_FRIENDS.isActive() && AuthServer.isElyBy && ElyAccount.isLinked

    internal fun select(original: FriendsService): FriendsService {
        val ely = elyby
        return when {
            ely != null && elyFriendsActive() -> ely
            UserApiServices.stubbing() -> StubFriendsService
            else -> original
        }
    }
}

class SwitchingFriendsService internal constructor(private val original: FriendsService) : FriendsService {
    private val current: FriendsService get() = FriendsServices.select(original)

    override fun getFriendData(friendData: Consumer<FriendData>): ResultCode = current.getFriendData(friendData)

    override fun removeFriend(id: UUID): ResultCode = current.removeFriend(id)

    override fun acceptIncomingFriendRequest(id: UUID): ResultCode = current.acceptIncomingFriendRequest(id)

    override fun declineIncomingFriendRequest(id: UUID): ResultCode = current.declineIncomingFriendRequest(id)

    override fun sendFriendRequest(name: String): ResultCode = current.sendFriendRequest(name)

    override fun sendFriendRequest(id: UUID): ResultCode = current.sendFriendRequest(id)

    override fun revokeOutgoingFriendRequest(id: UUID): ResultCode = current.revokeOutgoingFriendRequest(id)

    override fun updateFriendSettings(enabled: Boolean, acceptInvites: Boolean): ResultCode =
        current.updateFriendSettings(enabled, acceptInvites)

    override fun presence(status: String): PresenceResponse = current.presence(status)

    override fun getFriendsPollInterval(): Optional<Duration> = current.friendsPollInterval

    override fun getPresencePollInterval(): Optional<Duration> = current.presencePollInterval
}

/** No friends, no presence, every change refused as unavailable; never touches the network. */
object StubFriendsService : FriendsService {
    override fun getFriendData(friendData: Consumer<FriendData>): ResultCode {
        friendData.accept(FriendData.empty())
        return ResultCode.SUCCESS
    }

    override fun removeFriend(id: UUID) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun acceptIncomingFriendRequest(id: UUID) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun declineIncomingFriendRequest(id: UUID) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun sendFriendRequest(name: String) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun sendFriendRequest(id: UUID) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun revokeOutgoingFriendRequest(id: UUID) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun updateFriendSettings(enabled: Boolean, acceptInvites: Boolean) = ResultCode.SERVICE_NOT_AVAILABLE

    override fun presence(status: String): PresenceResponse = PresenceResponse.empty()
}
//?}
