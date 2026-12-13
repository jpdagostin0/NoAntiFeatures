package io.github.jpdagostin0.noantifeatures.config

import io.github.jpdagostin0.noantifeatures.features.Toggle
import org.spongepowered.configurate.serialize.ScalarSerializer
import org.spongepowered.configurate.serialize.SerializationException
import java.lang.reflect.Type
import java.util.function.Predicate

/**
 * YAML 1.1 reads unquoted ON/OFF (and yes/no, true/false) as booleans, so a hand-edited
 * `flag: ON` arrives here as `true`; map those back instead of failing the whole config.
 */
object ToggleSerializer : ScalarSerializer<Toggle>(Toggle::class.java) {
    override fun deserialize(type: Type, obj: Any): Toggle = when (obj) {
        is Boolean -> if (obj) Toggle.ON else Toggle.OFF
        else -> Toggle.entries.firstOrNull { it.name.equals(obj.toString().trim(), ignoreCase = true) }
            ?: throw SerializationException(type, "Expected DEFAULT, ON or OFF, got $obj")
    }

    override fun serialize(item: Toggle, typeSupported: Predicate<Class<*>>): Any = item.name
}
