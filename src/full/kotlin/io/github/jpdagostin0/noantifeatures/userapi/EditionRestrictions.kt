package io.github.jpdagostin0.noantifeatures.userapi

import com.mojang.authlib.minecraft.BanDetails
import com.mojang.authlib.minecraft.UserApiService.UserFlag
import com.mojang.authlib.minecraft.UserApiService.UserProperties
import io.github.jpdagostin0.noantifeatures.features.EditionFeatures

/** ignore_multiplayer_restrictions and bypass_global_ban (full edition only). */
object EditionRestrictions {
    private const val UNRESTRICT = 1
    private const val UNBAN = 2

    fun mask(): Int {
        var mask = 0
        if (EditionFeatures.IGNORE_MULTIPLAYER_RESTRICTIONS.isActive()) mask = mask or UNRESTRICT
        if (EditionFeatures.BYPASS_GLOBAL_BAN.isActive()) mask = mask or UNBAN
        return mask
    }

    fun apply(mask: Int, flags: MutableSet<UserFlag>) {
        if (mask and UNRESTRICT != 0) {
            flags += UserFlag.SERVERS_ALLOWED
            flags += UserFlag.REALMS_ALLOWED
        }
    }

    fun bannedScopes(mask: Int, properties: UserProperties): Map<String, BanDetails> =
        if (mask and UNBAN != 0) emptyMap() else properties.bannedScopes()
}
