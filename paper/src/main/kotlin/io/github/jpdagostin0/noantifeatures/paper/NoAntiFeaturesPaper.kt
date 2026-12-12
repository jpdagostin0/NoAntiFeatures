package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import org.bukkit.plugin.java.JavaPlugin

class NoAntiFeaturesPaper : JavaPlugin() {
    override fun onEnable() {
        val path = dataFolder.toPath().resolve("config.yml")
        ConfigManager.init(path)
        logger.info("Loaded config from $path")
    }
}
