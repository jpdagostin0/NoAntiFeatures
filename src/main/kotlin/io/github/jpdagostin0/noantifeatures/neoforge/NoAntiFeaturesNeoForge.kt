package io.github.jpdagostin0.noantifeatures.neoforge

//? if neoforge {
/*import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.fml.loading.FMLPaths

@Mod(NoAntiFeatures.MOD_ID)
class NoAntiFeaturesNeoForge(container: ModContainer) {
    init {
        NoAntiFeatures.init(FMLPaths.CONFIGDIR.get())

        //? if >=1.21.9 {
        val dist = FMLEnvironment.getDist()
        //?} else
        //val dist = FMLEnvironment.dist
        if (dist.isClient) NeoForgeClient.register(container)
    }
}
*///?}
