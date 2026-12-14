package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.features.Environment
import io.github.jpdagostin0.noantifeatures.features.McVersion
import io.github.jpdagostin0.noantifeatures.features.Platform
import io.github.jpdagostin0.noantifeatures.paper.chat.ServerChatFeatures
import org.bukkit.plugin.java.JavaPlugin

class NoAntiFeaturesPaper : JavaPlugin() {
    private val chat by lazy { ServerChatFeatures(this) }

    override fun onEnable() {
        // "1.21.11-R0.1-SNAPSHOT" / "26.4.build.64-alpha" -> leading numeric part
        val environment = Environment(McVersion.parse(server.bukkitVersion), Platform.PAPER)
        val path = dataFolder.toPath().resolve("config.yml")
        ConfigManager.init(path, environment)
        logger.info("Loaded config from $path ($environment)")
        chat.enable()
        // Edition-specific: paper/src/elyby or paper/src/noelyby
        PaperElyBy.enable(this)
    }

    override fun onDisable() {
        PaperElyBy.disable()
        chat.disable()
    }
}
