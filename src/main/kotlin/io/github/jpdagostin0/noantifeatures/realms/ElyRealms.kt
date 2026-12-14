package io.github.jpdagostin0.noantifeatures.realms

import com.mojang.realmsclient.dto.RealmsServer
import com.mojang.realmsclient.exception.RealmsServiceException
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import io.github.jpdagostin0.noantifeatures.advert.AdvertDiscovery
import io.github.jpdagostin0.noantifeatures.advert.RealmsJson
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.userapi.AuthServer
import net.minecraft.SharedConstants
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.multiplayer.resolver.ServerAddress
import net.minecraft.client.multiplayer.resolver.ServerNameResolver
import java.util.concurrent.ConcurrentHashMap
//? if >=1.20.2 {
import com.mojang.realmsclient.client.RealmsError
//?}
//? if <1.21.9 {
/*import net.minecraft.client.User
*///?}

/**
 * elyby_realms on the client: the Realms screens list servers advertised by Ely.by friends and
 * servers joined by typing their address into "Enter Invite Code".
 * Mixins on RealmsClient route every Realms API request through [answer]/[afterResponse]:
 * with a third-party (Ely.by) session nothing reaches Mojang's Realms service and the screens get
 * local answers; with a Mojang session the real service is used and the local servers are appended
 * (invite codes that are addresses are still handled here, real codes go to Mojang).
 */
object ElyRealms {
    /** How long the Realms list request (a background thread) waits for discovery and pings. */
    private const val LIST_WAIT_MS = 8_000L
    private const val PING_WAIT_MS = 4_000L

    /** Advertised servers the player chose to "leave" this session. */
    private val hidden = ConcurrentHashMap.newKeySet<Long>()

    private val active get() = Features.ELYBY_REALMS.isActive()

    private val clientVersion get() = Features.environment.minecraft.raw

    private val protocol get() = SharedConstants.getProtocolVersion()

    /** Vanilla's Multiplayer resolution (SRV records, default port). */
    private val resolver = JoinedServers.Resolver { code ->
        if (!ServerAddress.isValidAddress(code)) return@Resolver null
        val address = ServerAddress.parseString(code)
        ServerNameResolver.DEFAULT.resolveAddress(address).map {
            JoinedServers.Target(it.asInetSocketAddress(), address.host, address.port)
        }.orElse(null)
    }

    /** True when the real Realms service must not be contacted. */
    @JvmStatic
    fun takeover(): Boolean = active && (AuthServer.isThirdParty || !mojangSession())

    //? if <1.21.9 {
    /*private fun mojangSession() = Minecraft.getInstance().user.type == User.Type.MSA
    *///?} else {
    private fun mojangSession() = true
    //?}

    /** Local response for a Realms request, or null to let the real request run. Throws for unsupported requests. */
    @JvmStatic
    fun answer(url: String): String? {
        if (!active) return null
        RealmsJson.redeemedCode(url)?.takeIf(JoinedServers::isAddress)?.let { return redeem(it) }
        val path = RealmsJson.pathOf(url)
        val id = RealmsJson.idInPath(path)
        val local = id != null && RealmsJson.isLocalId(id)
        if (!local && !takeover()) return null
        if (local && path.startsWith("invites/")) leave(id!!)
        return RealmsJson.answer(path, entries(path), clientVersion) ?: throw unsupported(path)
    }

    /** Appends local servers to the real server list (Mojang sessions). */
    @JvmStatic
    fun afterResponse(url: String, body: String?): String? {
        if (body == null || !active || takeover()) return body
        val path = RealmsJson.pathOf(url)
        if (path != "worlds") return body
        return RealmsJson.mergeServerList(body, entries(path), clientVersion)
    }

    /** "Play" on a local server joins it like a multiplayer server. True when handled. */
    @JvmStatic
    fun play(server: RealmsServer?, parent: Screen): Boolean {
        if (server == null || !active || !RealmsJson.isLocalId(server.id)) return false
        val entry = known().firstOrNull { RealmsJson.idFor(it) == server.id } ?: return false
        NoAntiFeatures.LOGGER.info("Joining Realm {} at {}", entry.name, entry.address)
        AdvertConnect.connect(parent, entry.name, entry.address)
        return true
    }

    /** "Join Realm" with a server address as the code: ping it, then list it from now on. */
    private fun redeem(code: String): String {
        try {
            JoinedServers.join(code, resolver, protocol)
            return ""
        } catch (e: Exception) {
            NoAntiFeatures.LOGGER.warn("Couldn't add {} as a Realm: {}", code, e.message)
            throw failure(404, "No Minecraft server answered at $code")
        }
    }

    private fun leave(id: Long) {
        JoinedServers.current().firstOrNull { RealmsJson.idFor(it) == id }?.let { JoinedServers.leave(it.key); return }
        hidden += id
    }

    /**
     * Ely.by is only contacted for Ely.by sessions or once an Ely.by account is linked; Mojang
     * sessions otherwise get just the servers joined through the invite code box.
     */
    private fun discovers(): Boolean = AuthServer.isElyBy || ElyAccount.isLinked

    private fun adverts(): List<RealmEntry> =
        if (discovers()) AdvertDiscovery.current().map { it.toEntry(clientVersion) } else emptyList()

    private fun known(): List<RealmEntry> =
        (adverts() + JoinedServers.current())
            .filter { RealmsJson.idFor(it) !in hidden }

    private fun entries(path: String): List<RealmEntry> {
        // Realms requests can start while Minecraft is still being constructed (26.4 feature flags)
        val minecraft: Minecraft = (Minecraft.getInstance() as Minecraft?) ?: return known()
        val nickname: String = (minecraft.user as net.minecraft.client.User?)?.name ?: return known()
        val list = path == "worlds" || path == "worlds/listUserWorldsOfType/any"
        val discover = discovers()
        if (discover) AdvertDiscovery.refresh(nickname)
        // Realms requests normally run on worker threads; never wait on the render thread
        if (!list || minecraft.isSameThread) return known()
        // Discovery runs on its own thread meanwhile
        val joined = JoinedServers.refresh(resolver, protocol, PING_WAIT_MS)
        val adverts =
            if (discover) AdvertDiscovery.await(nickname, LIST_WAIT_MS).map { it.toEntry(clientVersion) } else emptyList()
        return (adverts + joined).filter { RealmsJson.idFor(it) !in hidden }
    }

    private fun unsupported(path: String): RealmsServiceException {
        NoAntiFeatures.LOGGER.debug("Ely.by Realms: refusing unsupported request {}", path)
        return failure(501, "Not available for Ely.by Realms")
    }

    private fun failure(status: Int, message: String): RealmsServiceException {
        //? if >=1.20.2 {
        return RealmsServiceException(RealmsError.CustomError.noPayload(status))
        //?} else {
        /*return RealmsServiceException(status, message)
        *///?}
    }
}
