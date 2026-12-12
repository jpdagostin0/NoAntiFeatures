package io.github.jpdagostin0.noantifeatures.features

/** Where the code is running; features declare which of these they apply to. */
enum class Platform {
    /** Fabric or NeoForge on the client (integrated server included). */
    CLIENT,

    /** Fabric or NeoForge on a dedicated server. */
    MOD_SERVER,

    /** Paper/Spigot plugin. */
    PAPER,
}

/** Runtime facts every feature decision depends on, set once by the platform entrypoint. */
data class Environment(val minecraft: McVersion, val platform: Platform)
