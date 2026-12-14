package io.github.jpdagostin0.noantifeatures.neoforge

//? if neoforge && >=1.20.5 {
/*import io.github.jpdagostin0.noantifeatures.client.ConfigScreen
import net.neoforged.fml.ModContainer
import net.neoforged.fml.ModList
import net.neoforged.neoforge.client.gui.IConfigScreenFactory

/** NeoForge's mod list shows the mod on its own; the config button needs Cloth Config. */
object NeoForgeClient {
    fun register(container: ModContainer) {
        if (!ModList.get().isLoaded("cloth_config")) return
        container.registerExtensionPoint(
            IConfigScreenFactory::class.java,
            IConfigScreenFactory { _, parent -> ConfigScreen.create(parent) },
        )
    }
}
*///?}
//? if neoforge && <1.20.5 {
/*import io.github.jpdagostin0.noantifeatures.client.ConfigScreen
import net.neoforged.fml.ModContainer
import net.neoforged.fml.ModList
import net.neoforged.neoforge.client.ConfigScreenHandler
import java.util.function.Supplier

/** NeoForge's mod list shows the mod on its own; the config button needs Cloth Config. */
object NeoForgeClient {
    fun register(container: ModContainer) {
        if (!ModList.get().isLoaded("cloth_config")) return
        container.registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory::class.java,
            Supplier { ConfigScreenHandler.ConfigScreenFactory { _, parent -> ConfigScreen.create(parent) } },
        )
    }
}
*///?}
