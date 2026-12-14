package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.features.Edition
import org.bukkit.plugin.java.JavaPlugin

/** This edition has no Ely.by support; point to the version that does. */
internal object PaperElyBy {
    fun enable(plugin: JavaPlugin) {
        plugin.logger.info(
            "This is the ${Edition.CURRENT.id} edition, which leaves out some features. " +
                "Full version: ${Edition.FULL_VERSION_URL}",
        )
    }

    fun disable() = Unit
}
