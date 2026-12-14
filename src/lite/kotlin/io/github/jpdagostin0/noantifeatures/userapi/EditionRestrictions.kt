package io.github.jpdagostin0.noantifeatures.userapi

import com.mojang.authlib.minecraft.BanDetails
import com.mojang.authlib.minecraft.UserApiService.UserFlag
import com.mojang.authlib.minecraft.UserApiService.UserProperties

/** Store editions leave multiplayer restrictions and bans alone. */
object EditionRestrictions {
    fun mask(): Int = 0

    @Suppress("UNUSED_PARAMETER")
    fun apply(mask: Int, flags: MutableSet<UserFlag>) = Unit

    @Suppress("UNUSED_PARAMETER")
    fun bannedScopes(mask: Int, properties: UserProperties): Map<String, BanDetails> = properties.bannedScopes()
}
