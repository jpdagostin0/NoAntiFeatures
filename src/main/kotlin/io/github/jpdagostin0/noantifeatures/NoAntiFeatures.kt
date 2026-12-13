package io.github.jpdagostin0.noantifeatures

import io.github.jpdagostin0.noantifeatures.advert.AdvertDiscovery
import io.github.jpdagostin0.noantifeatures.advert.AdvertPublisher
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.TokenStores
//? if >=26.2 {
import io.github.jpdagostin0.noantifeatures.elyby.client.ElyFriendsService
import io.github.jpdagostin0.noantifeatures.userapi.FriendsServices
//?}
import io.github.jpdagostin0.noantifeatures.features.Environment
import io.github.jpdagostin0.noantifeatures.features.McVersion
import io.github.jpdagostin0.noantifeatures.features.Platform
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.file.Path

/** Loader-independent mod entry; each loader entrypoint calls [init]. */
object NoAntiFeatures {
    const val MOD_ID = "noantifeatures"

    @JvmField
    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    fun init(configDir: Path, minecraftVersion: String, client: Boolean) {
        val environment = Environment(
            McVersion.parse(minecraftVersion),
            if (client) Platform.CLIENT else Platform.MOD_SERVER,
        )
        val path = configDir.resolve("$MOD_ID.yml")
        ConfigManager.init(path, environment)
        ElyAccount.store = TokenStores.create(configDir, preferKeyring = client)
        //? if >=26.2 {
        // The vanilla Friends List uses the Ely.by friends while elyby_friends is active
        if (client) FriendsServices.elyby = ElyFriendsService
        //?}
        LOGGER.info("Loaded config from {} ({})", path, environment)

        // realms: advertising skin publisher (servers), discovery cache (clients)
        if (client) {
            AdvertDiscovery.cacheFile = configDir.resolve("$MOD_ID-realms-cache.txt")
        } else {
            AdvertPublisher.start(configDir.resolve("$MOD_ID-advert.json"), minecraftVersion)
        }
    }
}
