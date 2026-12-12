package io.github.jpdagostin0.noantifeatures.config

import io.github.jpdagostin0.noantifeatures.features.Environment
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.features.Toggle
import java.nio.file.Path

/** Process-wide config state; each platform calls [init] with its config file path. */
object ConfigManager {
    private lateinit var file: YamlConfigFile<NoAntiFeaturesConfig>

    @JvmStatic
    var config = NoAntiFeaturesConfig()
        private set

    fun init(path: Path, environment: Environment) {
        Features.environment = environment
        file = yamlConfigFile(path)
        reload()
    }

    fun reload() {
        val loaded = file.load()
        // List every flag that exists here so the YAML documents what can be toggled
        val missing = Features.available().filter { it.id !in loaded.features }
        if (missing.isNotEmpty()) {
            missing.forEach { loaded.features[it.id] = Toggle.DEFAULT }
            file.save(loaded)
        }
        config = loaded
    }

    fun save() = file.save(config)
}
