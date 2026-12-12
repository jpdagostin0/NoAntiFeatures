package io.github.jpdagostin0.noantifeatures.config

import java.nio.file.Path

/** Process-wide config state; each platform calls [init] with its config file path. */
object ConfigManager {
    private lateinit var file: YamlConfigFile<NoAntiFeaturesConfig>

    var config = NoAntiFeaturesConfig()
        private set

    fun init(path: Path) {
        file = yamlConfigFile(path)
        reload()
    }

    fun reload() {
        config = file.load()
    }

    fun save() = file.save(config)
}
