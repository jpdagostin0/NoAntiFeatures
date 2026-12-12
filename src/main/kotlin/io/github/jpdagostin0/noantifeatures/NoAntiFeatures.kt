package io.github.jpdagostin0.noantifeatures

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.file.Path

/** Loader-independent mod entry; each loader entrypoint calls [init]. */
object NoAntiFeatures {
    const val MOD_ID = "noantifeatures"

    @JvmField
    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    fun init(configDir: Path) {
        val path = configDir.resolve("$MOD_ID.yml")
        ConfigManager.init(path)
        LOGGER.info("Loaded config from {}", path)
    }
}
