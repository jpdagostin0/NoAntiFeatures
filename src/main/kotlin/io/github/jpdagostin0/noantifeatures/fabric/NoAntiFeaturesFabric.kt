package io.github.jpdagostin0.noantifeatures.fabric

//? if fabric {
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import net.fabricmc.api.EnvType
import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader

class NoAntiFeaturesFabric : ModInitializer {
    override fun onInitialize() {
        val loader = FabricLoader.getInstance()
        NoAntiFeatures.init(
            loader.configDir,
            loader.getModContainer("minecraft").get().metadata.version.friendlyString,
            loader.environmentType == EnvType.CLIENT,
        )
    }
}
//?}
