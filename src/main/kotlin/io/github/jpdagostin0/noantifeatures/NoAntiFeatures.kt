package io.github.jpdagostin0.noantifeatures

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.TokenStores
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
        LOGGER.info("Loaded config from {} ({})", path, environment)
    }
}
