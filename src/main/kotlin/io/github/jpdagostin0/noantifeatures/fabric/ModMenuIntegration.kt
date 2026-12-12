package io.github.jpdagostin0.noantifeatures.fabric

//? if fabric {
import com.terraformersmc.modmenu.api.ConfigScreenFactory
import com.terraformersmc.modmenu.api.ModMenuApi
import io.github.jpdagostin0.noantifeatures.client.ConfigScreen
import net.fabricmc.loader.api.FabricLoader

/** Mod Menu lists the mod on its own; the config button needs Cloth Config. */
class ModMenuIntegration : ModMenuApi {
    override fun getModConfigScreenFactory(): ConfigScreenFactory<*> =
        if (FabricLoader.getInstance().isModLoaded("cloth-config")) {
            ConfigScreenFactory { parent -> ConfigScreen.create(parent) }
        } else {
            super.getModConfigScreenFactory()
        }
}
//?}
