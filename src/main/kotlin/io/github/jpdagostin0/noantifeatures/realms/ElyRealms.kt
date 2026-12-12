package io.github.jpdagostin0.noantifeatures.realms

import com.mojang.realmsclient.dto.RealmsServer
import com.mojang.realmsclient.exception.RealmsServiceException
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import io.github.jpdagostin0.noantifeatures.advert.Advert
import io.github.jpdagostin0.noantifeatures.advert.AdvertDiscovery
import io.github.jpdagostin0.noantifeatures.advert.RealmsJson
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.userapi.AuthServer
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import java.util.concurrent.ConcurrentHashMap
//? if >=1.21 {
import com.mojang.realmsclient.client.RealmsError
//?}
//? if <1.21.11 {
/*import net.minecraft.client.User
*///?}

/**
 * elyby_realms on the client: the Realms screens list servers advertised by Ely.by friends.
 * Mixins on RealmsClient route every Realms API request through [answer]/[afterResponse]:
 * with a third-party (Ely.by) session nothing reaches Mojang's Realms service and the screens get
 * local answers ("compatible", no invites, the advertised servers); with a Mojang session the real
 * service is used and the advertised servers are appended to its list.
 */
object ElyRealms {
    /** How long the Realms list request (a background thread) waits for discovery. */
    private const val LIST_WAIT_MS = 8_000L

    /** Advertised servers the player chose to "leave" this session. */
    private val hidden = ConcurrentHashMap.newKeySet<Long>()

    private val active get() = Features.ELYBY_REALMS.isActive()

    private val clientVersion get() = Features.environment.minecraft.raw

    /** True when the real Realms service must not be contacted. */
    @JvmStatic
    fun takeover(): Boolean = active && (AuthServer.isThirdParty || !mojangSession())

    //? if <1.21.11 {
    /*private fun mojangSession() = Minecraft.getInstance().user.type == User.Type.MSA
    *///?} else {
    private fun mojangSession() = true
    //?}

    /** Local response for a Realms request, or null to let the real request run. Throws for unsupported requests. */
    @JvmStatic
    fun answer(url: String): String? {
        if (!active) return null
        val path = RealmsJson.pathOf(url)
        val id = RealmsJson.idInPath(path)
        val advertised = id != null && RealmsJson.isAdvertId(id)
        if (!advertised && !takeover()) return null
        if (advertised && path.startsWith("invites/")) hidden += id!!
        return RealmsJson.answer(path, adverts(path), clientVersion) ?: throw unsupported(path)
    }

    /** Appends advertised servers to the real server list (Mojang sessions). */
    @JvmStatic
    fun afterResponse(url: String, body: String?): String? {
        if (body == null || !active || takeover()) return body
        val path = RealmsJson.pathOf(url)
        if (path != "worlds") return body
        return RealmsJson.mergeServerList(body, adverts(path), clientVersion)
    }

    /** "Play" on an advertised server joins it like a multiplayer server. True when handled. */
    @JvmStatic
    fun play(server: RealmsServer?, parent: Screen): Boolean {
        if (server == null || !active || !RealmsJson.isAdvertId(server.id)) return false
        val advert = AdvertDiscovery.current().firstOrNull { RealmsJson.idFor(it) == server.id } ?: return false
        NoAntiFeatures.LOGGER.info("Joining {}'s advertised server {}", advert.owner, advert.hostAndPort)
        AdvertConnect.connect(parent, advert)
        return true
    }

    private fun adverts(path: String): List<Advert> {
        // Realms requests can start while Minecraft is still being constructed (26.4 feature flags)
        val minecraft: Minecraft = (Minecraft.getInstance() as Minecraft?) ?: return AdvertDiscovery.current()
        val nickname: String = (minecraft.user as net.minecraft.client.User?)?.name ?: return AdvertDiscovery.current()
        val list = path == "worlds" || path == "worlds/listUserWorldsOfType/any"
        // Realms requests normally run on worker threads; never wait on the render thread
        val adverts = if (list && !minecraft.isSameThread) {
            AdvertDiscovery.await(nickname, LIST_WAIT_MS)
        } else {
            AdvertDiscovery.refresh(nickname)
            AdvertDiscovery.current()
        }
        return adverts.filter { RealmsJson.idFor(it) !in hidden }
    }

    private fun unsupported(path: String): RealmsServiceException {
        NoAntiFeatures.LOGGER.debug("Ely.by Realms: refusing unsupported request {}", path)
        //? if >=1.21 {
        return RealmsServiceException(RealmsError.CustomError.noPayload(501))
        //?} else {
        /*return RealmsServiceException(501, "Not available for Ely.by Realms")
        *///?}
    }
}
