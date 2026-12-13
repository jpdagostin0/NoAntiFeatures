package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.TokenStores
import io.github.jpdagostin0.noantifeatures.advert.AdvertPublisher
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
        ElyAccount.store = TokenStores.create(dataFolder.toPath(), preferKeyring = false)
        getCommand("noantifeatures")?.let { command ->
            val elyby = ElyByCommand(this)
            command.setExecutor(elyby)
            command.tabCompleter = elyby
        }
        logger.info("Loaded config from $path ($environment)")
        chat.enable()

        // realms: keeps the advertising skin on the owner's ely.by profile in sync (elyby_advertise)
        AdvertPublisher.start(dataFolder.toPath().resolve("advert.json"), server.minecraftVersion)
    }

    override fun onDisable() {
        AdvertPublisher.stop()
        chat.disable()
    }
}
