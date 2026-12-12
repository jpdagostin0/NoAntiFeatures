package io.github.jpdagostin0.noantifeatures.features

/**
 * Bundles of feature defaults. [AUTO] resolves to a concrete profile for the running
 * Minecraft version; each feature then decides its own default for that profile and version.
 */
enum class Profile {
    /** Picks the recommended profile for the running Minecraft version. */
    AUTO,

    /** Nothing removed; behaves like the unmodded game unless a flag is set explicitly. */
    VANILLA,

    /** Privacy and anti-reporting fixes that don't change how servers see you. */
    RECOMMENDED,

    /** Everything, including fixes that change what servers receive (e.g. no chat signing at all). */
    MAXIMAL;

    /**
     * Version-specific choices live in each [Feature]'s defaults (they receive the version too),
     * so AUTO only has to pick the base profile.
     */
    fun resolve(): Profile = if (this == AUTO) RECOMMENDED else this
}

/** Per-feature override in the config file. */
enum class Toggle {
    /** Follow the profile. */
    DEFAULT,
    ON,
    OFF,
}
