package io.github.jpdagostin0.noantifeatures.userapi

import com.mojang.authlib.exceptions.MinecraftClientException
import com.mojang.authlib.minecraft.TelemetrySession
import com.mojang.authlib.minecraft.UserApiService
import com.mojang.authlib.minecraft.UserApiService.UserProperties
import com.mojang.authlib.minecraft.report.AbuseReportLimits
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import io.github.jpdagostin0.noantifeatures.features.Features
import java.util.UUID
import java.util.concurrent.Executor
//? if >=1.20.3 {
import com.mojang.authlib.exceptions.AuthenticationException
//?}
//? if >=26.3 {
import com.mojang.authlib.services.request.AbuseReportRequest
import com.mojang.authlib.services.response.KeyPairResponse
//?} else {
/*import com.mojang.authlib.yggdrasil.request.AbuseReportRequest
import com.mojang.authlib.yggdrasil.response.KeyPairResponse
*///?}

/**
 * The client's UserApiService. With [UserApiServices.stubbing] the Minecraft-services calls a
 * third-party auth server doesn't implement (player attributes, certificates, blocklist,
 * telemetry) are answered locally: Ely.by implements none of them, so nothing is sent there;
 * other servers are tried and fall back quietly. On Mojang accounts everything is delegated.
 */
class WrappedUserApiService(private val delegate: UserApiService) : UserApiService {
    private val elyStub: Boolean get() = AuthServer.isElyBy && UserApiServices.stubbing()

    //? if >=1.20.3 {
    // Minecraft caches this in a future; UserApiMinecraftMixin filters the properties on every read.
    override fun fetchProperties(): UserProperties {
        if (!UserApiServices.stubbing()) return delegate.fetchProperties()
        if (AuthServer.isElyBy) return UserApiService.OFFLINE_PROPERTIES
        return try {
            delegate.fetchProperties()
        } catch (e: AuthenticationException) {
            NoAntiFeatures.LOGGER.info("Auth server has no player attributes ({}); using defaults", e.message)
            UserApiService.OFFLINE_PROPERTIES
        }
    }
    //?} else {
    /*// Minecraft calls this on every read, so the filter runs here.
    override fun properties(): UserProperties =
        UserApiServices.filter(if (elyStub) UserApiService.OFFLINE_PROPERTIES else delegate.properties())
    *///?}

    override fun isBlockedPlayer(playerID: UUID): Boolean = if (elyStub) false else delegate.isBlockedPlayer(playerID)

    override fun refreshBlockList() {
        if (!elyStub) delegate.refreshBlockList()
    }

    override fun newTelemetrySession(executor: Executor): TelemetrySession =
        if (Features.TELEMETRY.isActive() || UserApiServices.stubbing()) TelemetrySession.DISABLED
        else delegate.newTelemetrySession(executor)

    override fun getKeyPair(): KeyPairResponse? {
        if (!UserApiServices.stubbing()) return delegate.keyPair
        if (AuthServer.isElyBy) return null
        return try {
            delegate.keyPair
        } catch (e: MinecraftClientException) {
            NoAntiFeatures.LOGGER.info("Auth server has no player certificates ({})", e.message)
            null
        }
    }

    override fun reportAbuse(request: AbuseReportRequest) = delegate.reportAbuse(request)

    override fun canSendReports(): Boolean = if (elyStub) false else delegate.canSendReports()

    override fun getAbuseReportLimits(): AbuseReportLimits = delegate.abuseReportLimits
}
