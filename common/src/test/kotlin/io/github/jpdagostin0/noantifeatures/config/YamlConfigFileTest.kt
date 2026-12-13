package io.github.jpdagostin0.noantifeatures.config

import io.github.jpdagostin0.noantifeatures.features.Toggle
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class YamlConfigFileTest {
    @Test
    fun unquotedOnOffLoad() {
        val path = Files.createTempDirectory("naf").resolve("config.yml")
        Files.writeString(path, "features:\n  a: ON\n  b: OFF\n  c: DEFAULT\n  d: 'ON'\n  e: yes\n")
        val config = yamlConfigFile<NoAntiFeaturesConfig>(path).load()
        assertEquals(Toggle.ON, config.features["a"])
        assertEquals(Toggle.OFF, config.features["b"])
        assertEquals(Toggle.DEFAULT, config.features["c"])
        assertEquals(Toggle.ON, config.features["d"])
        assertEquals(Toggle.ON, config.features["e"])
        // Saved back in a form that round-trips
        val reloaded = yamlConfigFile<NoAntiFeaturesConfig>(path).load()
        assertEquals(config.features, reloaded.features)
        assertTrue(Files.readString(path).contains("a: 'ON'") || Files.readString(path).contains("a: \"ON\""), Files.readString(path))
    }
}
