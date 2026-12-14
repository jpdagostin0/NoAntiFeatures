package io.github.jpdagostin0.noantifeatures.config

import io.github.jpdagostin0.noantifeatures.features.Edition
import io.github.jpdagostin0.noantifeatures.features.Toggle
import org.spongepowered.configurate.CommentedConfigurationNode
import org.spongepowered.configurate.yaml.NodeStyle
import org.spongepowered.configurate.yaml.YamlConfigurationLoader
import java.nio.file.Files
import java.nio.file.Path

/** A YAML file mapped to [type] with Configurate's object mapper. */
class YamlConfigFile<T : Any>(val path: Path, private val type: Class<T>) {
    private val loader = YamlConfigurationLoader.builder()
        .path(path)
        .nodeStyle(NodeStyle.BLOCK)
        .indent(2)
        .defaultOptions { options -> options.serializers { it.register(Toggle::class.java, ToggleSerializer) } }
        .build()

    /** Reads the file (creating it with defaults if absent) and writes back any missing keys. */
    fun load(): T {
        path.parent?.let(Files::createDirectories)
        val node = loader.load()
        val value = node.get(type) ?: error("Could not map $path to ${type.simpleName}")
        save(value, node)
        return value
    }

    fun save(value: T) = save(value, loader.createNode())

    private fun save(value: T, node: CommentedConfigurationNode) {
        path.parent?.let(Files::createDirectories)
        node.set(type, value)
        if (!Edition.CURRENT.hasElyBy) {
            // Editions without Ely.by support don't write its settings
            node.removeChild("elyby")
            val features = node.node("features")
            features.childrenMap().keys.filter { it.toString().startsWith("elyby_") }.forEach(features::removeChild)
        }
        loader.save(node)
    }
}

inline fun <reified T : Any> yamlConfigFile(path: Path) = YamlConfigFile(path, T::class.java)
