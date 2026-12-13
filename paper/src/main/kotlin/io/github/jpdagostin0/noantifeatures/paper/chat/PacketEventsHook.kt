package io.github.jpdagostin0.noantifeatures.paper.chat

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListener
import com.github.retrooper.packetevents.event.PacketListenerPriority

/** Keeps every PacketEvents type out of classes that load when the plugin is absent. */
class PacketEventsHook(listener: PacketListener) {
    private val registered = PacketEvents.getAPI().eventManager.registerListener(listener, PacketListenerPriority.NORMAL)

    fun unregister() = PacketEvents.getAPI().eventManager.unregisterListener(registered)
}
