package io.github.jpdagostin0.noantifeatures.features

/** Client flags only the full edition ships. */
object EditionFeatures {
    @JvmField
    val IGNORE_MULTIPLAYER_RESTRICTIONS =
        Features.feature("ignore_multiplayer_restrictions", Category.RESTRICTIONS, setOf(Platform.CLIENT), default = Defaults.recommended)

    @JvmField
    val BYPASS_GLOBAL_BAN =
        Features.feature("bypass_global_ban", Category.RESTRICTIONS, setOf(Platform.CLIENT), since = "1.19.1", default = Defaults.recommended)

    /** Called from [Features] so these register with the rest. */
    fun register() = Unit
}
