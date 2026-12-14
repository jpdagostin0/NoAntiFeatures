package io.github.jpdagostin0.noantifeatures.paper

import io.github.jpdagostin0.noantifeatures.advert.AdvertPublisher
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.TokenStores
import org.bukkit.plugin.java.JavaPlugin

/** Ely.by account link (console command) and the advertising skin publisher (elyby_advertise). */
internal object PaperElyBy {
    fun enable(plugin: JavaPlugin) {
        ElyAccount.store = TokenStores.create(plugin.dataFolder.toPath(), preferKeyring = false)
        plugin.getCommand("noantifeatures")?.let { command ->
            val elyby = ElyByCommand(plugin)
            command.setExecutor(elyby)
            command.tabCompleter = elyby
        }
        // realms: keeps the advertising skin on the owner's ely.by profile in sync
        AdvertPublisher.start(plugin.dataFolder.toPath().resolve("advert.json"), plugin.server.minecraftVersion)
    }

    fun disable() = AdvertPublisher.stop()
}
