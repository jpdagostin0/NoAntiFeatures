package io.github.jpdagostin0.noantifeatures.userapi

import com.mojang.authlib.minecraft.UserApiService
import com.mojang.authlib.minecraft.UserApiService.UserFlag
import com.mojang.authlib.minecraft.UserApiService.UserProperties
import io.github.jpdagostin0.noantifeatures.features.Features
import java.util.Collections
import java.util.EnumSet

/**
 * The one place the client's UserApiService is built and its account properties are read.
 * Called from mixin/client/UserApiMinecraftMixin; every decision is taken per call, so flags
 * toggle at runtime.
 */
object UserApiServices {
    /**
     * Startup shortcut: on Ely.by with elyby_stub_services, don't build the remote service at all
     * (on 1.19.2/1.20.1 building it already requests /player/attributes, which Ely.by answers 404).
     */
    @JvmStatic
    fun skipRemote(): UserApiService? =
        if (AuthServer.isElyBy && stubbing()) wrap(UserApiService.OFFLINE) else null

    /** Wraps the game's service; idempotent. */
    @JvmStatic
    fun wrap(service: UserApiService): UserApiService =
        service as? WrappedUserApiService ?: WrappedUserApiService(service)

    /** True when Minecraft-services calls should be answered locally (third-party auth + flag). */
    @JvmStatic
    fun stubbing(): Boolean = AuthServer.isThirdParty && stubFlag()

    /**
     * NeoForge builds the UserApiService before mods are constructed, so the config isn't loaded
     * yet; Ely.by implements none of these endpoints, so stub there until the flag can be read.
     */
    private fun stubFlag(): Boolean =
        if (featuresReady()) Features.ELYBY_STUB_SERVICES.isActive() else AuthServer.isElyBy

    private fun featuresReady(): Boolean = runCatching { Features.environment }.isSuccess

    private class Filtered(val input: UserProperties, val mask: Int, val output: UserProperties)

    @Volatile
    private var lastFiltered: Filtered? = null

    /**
     * Applies ignore_chat_restrictions and disable_profanity_filter (and, on 26.3+, the Ely.by
     * friends flags) to the account properties Minecraft reads, plus [EditionRestrictions].
     */
    @JvmStatic
    fun filter(properties: UserProperties): UserProperties {
        var mask = 0
        if (Features.IGNORE_CHAT_RESTRICTIONS.isActive()) mask = mask or UNRESTRICT
        if (Features.DISABLE_PROFANITY_FILTER.isActive()) mask = mask or NO_PROFANITY
        //? if >=26.3 {
        if (FriendsServices.elyFriendsActive()) mask = mask or ELY_FRIENDS
        //?}
        mask = mask or (EditionRestrictions.mask() shl EDITION_SHIFT)
        if (mask == 0) return properties

        lastFiltered?.let { if (it.input === properties && it.mask == mask) return it.output }

        val flags = EnumSet.noneOf(UserFlag::class.java).apply { addAll(properties.flags()) }
        if (mask and UNRESTRICT != 0) {
            flags += UserFlag.CHAT_ALLOWED
            //? if >=26.3 {
            flags -= UserFlag.CHAT_FRIENDS_ONLY
            //?}
        }
        if (mask and NO_PROFANITY != 0) flags -= UserFlag.PROFANITY_FILTER_ENABLED
        //? if >=26.3 {
        if (mask and ELY_FRIENDS != 0) {
            flags += UserFlag.FRIENDS_ENABLED
            flags += UserFlag.ACCEPT_FRIEND_INVITES
        }
        //?}
        val edition = mask shr EDITION_SHIFT
        EditionRestrictions.apply(edition, flags)
        val bannedScopes = EditionRestrictions.bannedScopes(edition, properties)

        val output = UserProperties(Collections.unmodifiableSet(flags), bannedScopes)
        lastFiltered = Filtered(properties, mask, output)
        return output
    }

    private const val UNRESTRICT = 1
    private const val EDITION_SHIFT = 8
    private const val NO_PROFANITY = 4
    private const val ELY_FRIENDS = 8
}
