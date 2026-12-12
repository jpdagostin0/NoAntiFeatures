package io.github.jpdagostin0.noantifeatures.paper.chat

import io.github.jpdagostin0.noantifeatures.features.Features
import org.bukkit.plugin.Plugin

/**
 * Paper side of the server chat flags. server_no_secure_profile needs nothing else; the packet
 * features use the PacketEvents plugin (a soft dependency, see plugin.yml).
 */
class ServerChatFeatures(private val plugin: Plugin) {
    private val secureProfile = SecureProfileOverride(plugin)
    private var packets: PacketEventsHook? = null

    fun enable() {
        secureProfile.start()
        val packetFeatures = listOf(Features.SERVER_STRIP_SIGNATURES, Features.SERVER_ADVERTISE_NO_REPORTS)
            .filter { it.isAvailable(Features.environment) }
        if (packetFeatures.isEmpty()) return
        if (!plugin.server.pluginManager.isPluginEnabled(PACKETEVENTS)) {
            plugin.logger.warning("Install the PacketEvents plugin to use ${packetFeatures.joinToString()}")
            return
        }
        packets = PacketEventsHook(ChatPacketListener(::enforcing))
    }

    fun disable() {
        packets?.unregister()
        packets = null
        secureProfile.stop()
    }

    private fun enforcing(): Boolean =
        try {
            plugin.server.isEnforcingSecureProfiles
        } catch (_: NoSuchMethodError) {
            // Bukkit API added it in 1.19.4
            secureProfile.enforcing()
        }

    private companion object {
        const val PACKETEVENTS = "packetevents"
    }
}
