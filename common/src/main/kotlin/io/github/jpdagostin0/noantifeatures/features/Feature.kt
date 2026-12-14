package io.github.jpdagostin0.noantifeatures.features

/**
 * One removable anti-feature. [since]/[until] bound the Minecraft versions where it exists
 * (inclusive, exclusive); outside them the flag is hidden and always inactive.
 * [default] decides the flag's value when the config leaves it on [Toggle.DEFAULT].
 */
class Feature(
    val id: String,
    val category: Category,
    val platforms: Set<Platform>,
    val since: String? = null,
    val until: String? = null,
    val default: (profile: Profile, minecraft: McVersion) -> Boolean,
) {
    fun isAvailable(env: Environment): Boolean =
        env.platform in platforms &&
            (category != Category.ELYBY || Edition.CURRENT.hasElyBy) &&
            (since == null || env.minecraft >= since) &&
            (until == null || env.minecraft < until)

    fun defaultFor(profile: Profile, env: Environment): Boolean = default(profile.resolve(), env.minecraft)

    /** Translation keys: `noantifeatures.feature.<id>` and `noantifeatures.feature.<id>.tooltip`. */
    val translationKey get() = "noantifeatures.feature.$id"

    /** For Java callers (mixins): `Features.TELEMETRY.isActive()`. */
    fun isActive(): Boolean = Features.isActive(this)

    override fun toString() = id
}

enum class Category {
    TELEMETRY,
    CHAT_REPORTING,
    RESTRICTIONS,
    ELYBY,
    SERVER,
}

/** Convenience defaults. */
object Defaults {
    /** On in RECOMMENDED and MAXIMAL. */
    val recommended: (Profile, McVersion) -> Boolean = { p, _ -> p != Profile.VANILLA }

    /** On only in MAXIMAL. */
    val maximal: (Profile, McVersion) -> Boolean = { p, _ -> p == Profile.MAXIMAL }
}
