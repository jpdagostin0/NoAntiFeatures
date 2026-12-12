package io.github.jpdagostin0.noantifeatures.paper.chat

import io.github.jpdagostin0.noantifeatures.features.Features
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * server_no_secure_profile on Paper: Bukkit has no setter for enforce-secure-profile, so this flips
 * the `enforceSecureProfile` field of the live DedicatedServerProperties (and restores it when the
 * flag goes off). Every vanilla check (login, chat decoding, login packet, status) reads that field,
 * so the server behaves exactly as with enforce-secure-profile=false; server.properties is untouched.
 *
 * Re-applied every second: commands such as /whitelist replace the properties object.
 * Paper 1.20.5+ runs with Mojang names; older Paper uses Spigot names, looked up in the reobf
 * mappings Paper ships inside the server jar.
 */
class SecureProfileOverride(private val plugin: Plugin) {
    private var task: BukkitTask? = null
    private var propertiesGetter: Method? = null
    private var console: Any? = null
    private var field: Field? = null

    /** The properties object seen last, with its enforceSecureProfile value from server.properties. */
    private var properties: Any? = null
    private var configured = true
    private var failed = false

    fun start() {
        task = plugin.server.scheduler.runTaskTimer(plugin, Runnable { apply() }, 0L, 20L)
    }

    fun stop() {
        task?.cancel()
        task = null
        val current = properties ?: return
        runCatching { field?.setBoolean(current, configured) }
    }

    /** False when this override currently turns enforcement off. */
    fun enforcing(): Boolean = properties?.let { runCatching { field?.getBoolean(it) }.getOrNull() } ?: true

    private fun apply() {
        if (failed) return
        try {
            val current = currentProperties()
            val field = field ?: locateField(current.javaClass).also { field = it }
            if (current !== properties) {
                properties = current
                configured = field.getBoolean(current)
            }
            val wanted = configured && !Features.SERVER_NO_SECURE_PROFILE.isActive()
            if (field.getBoolean(current) != wanted) {
                field.setBoolean(current, wanted)
                plugin.logger.info("enforce-secure-profile is now ${if (wanted) "on" else "off"} (server_no_secure_profile)")
            }
        } catch (e: Exception) {
            failed = true
            plugin.logger.warning(
                "server_no_secure_profile is unavailable on this server ($e); " +
                    "set enforce-secure-profile=false in server.properties instead",
            )
        }
    }

    private fun currentProperties(): Any {
        val console = console ?: plugin.server.javaClass.getMethod("getServer").invoke(plugin.server).also { console = it }
        val getter = propertiesGetter ?: findPropertiesGetter(console.javaClass).also { propertiesGetter = it }
        return getter.invoke(console)
    }

    private fun findPropertiesGetter(type: Class<*>): Method {
        var c: Class<*>? = type
        while (c != null) {
            c.declaredMethods.firstOrNull { it.parameterCount == 0 && it.returnType.simpleName == PROPERTIES_CLASS }
                ?.let { return it.apply { isAccessible = true } }
            c = c.superclass
        }
        error("no $PROPERTIES_CLASS getter on ${type.name}")
    }

    private fun locateField(type: Class<*>): Field {
        val name = runCatching { type.getDeclaredField(FIELD) }.map { FIELD }.getOrNull()
            ?: SpigotMappings.field(type.classLoader, "net/minecraft/server/dedicated/$PROPERTIES_CLASS", FIELD)
            ?: error("can't find $FIELD in ${type.name}")
        return type.getDeclaredField(name).apply {
            check(this.type == Boolean::class.javaPrimitiveType) { "$name is not a boolean" }
            isAccessible = true
        }
    }

    private companion object {
        const val PROPERTIES_CLASS = "DedicatedServerProperties"
        const val FIELD = "enforceSecureProfile"
    }
}
