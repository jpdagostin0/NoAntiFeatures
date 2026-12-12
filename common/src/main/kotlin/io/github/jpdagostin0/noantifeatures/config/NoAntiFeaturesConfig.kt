package io.github.jpdagostin0.noantifeatures.config

import org.spongepowered.configurate.objectmapping.ConfigSerializable

/**
 * The shared config, stored as YAML on every platform.
 * Fields need defaults: missing keys fall back to them and get written back on load.
 */
@ConfigSerializable
class NoAntiFeaturesConfig {
    /** Master switch for the mod/plugin. */
    var enabled: Boolean = true
}
