package io.github.jpdagostin0.noantifeatures.features

/**
 * Which build this is, set at build time with `-Pnaf.edition=<id>`. Store editions leave out what
 * their rules forbid; the full edition is published on GitHub.
 */
enum class Edition(val id: String, val hasElyBy: Boolean) {
    FULL("full", hasElyBy = true),
    MODRINTH("modrinth", hasElyBy = true),
    HANGAR("hangar", hasElyBy = false);

    val isFull: Boolean get() = this == FULL

    companion object {
        @JvmField
        val CURRENT: Edition = entries.first { it.id == BUILD_EDITION }

        const val FULL_VERSION_URL = "https://github.com/jpdagostin0/NoAntiFeatures/releases/latest"
    }
}
