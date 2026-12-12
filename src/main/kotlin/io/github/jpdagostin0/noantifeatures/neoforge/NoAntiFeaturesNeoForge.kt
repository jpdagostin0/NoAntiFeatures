package io.github.jpdagostin0.noantifeatures.neoforge

//? if neoforge {
/*import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import net.neoforged.fml.ModContainer
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.fml.loading.FMLPaths

@Mod(NoAntiFeatures.MOD_ID)
class NoAntiFeaturesNeoForge(container: ModContainer) {
    init {
        //? if >=1.21.9 {
        val dist = FMLEnvironment.getDist()
        //?} else
        //val dist = FMLEnvironment.dist
        val minecraft = ModList.get().getModContainerById("minecraft").get().modInfo.version.toString()
        NoAntiFeatures.init(FMLPaths.CONFIGDIR.get(), minecraft, dist.isClient)

        if (dist.isClient) NeoForgeClient.register(container)
    }
}
*///?}
