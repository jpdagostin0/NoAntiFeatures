package io.github.jpdagostin0.noantifeatures.fabric

//? if fabric {
import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader

class NoAntiFeaturesFabric : ModInitializer {
    override fun onInitialize() {
        NoAntiFeatures.init(FabricLoader.getInstance().configDir)
    }
}
//?}
