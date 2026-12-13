package io.github.jpdagostin0.noantifeatures.server

import io.github.jpdagostin0.noantifeatures.features.Features
import net.minecraft.network.chat.ChatType
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.PlayerChatMessage
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket

/**
 * server_strip_signatures / lan_strip_signatures: player chat leaves the server as a system message,
 * so no signed (reportable) message ever reaches a client.
 */
object ServerChat {
    /** Dedicated servers use the server flag, integrated (singleplayer/LAN) servers the LAN flag. */
    @JvmStatic
    fun shouldStrip(): Boolean =
        Features.SERVER_STRIP_SIGNATURES.isActive() || Features.LAN_STRIP_SIGNATURES.isActive()

    /**
     * The system chat packet showing [message] (already filtered for the recipient) the way the
     * client would have rendered it with [chatType], or null when the filter hides all of it.
     */
    @JvmStatic
    fun asSystemMessage(message: PlayerChatMessage, chatType: ChatType.Bound): ClientboundSystemChatPacket? {
        val mask = message.filterMask()
        //? if >=1.19.3 {
        val content: Component = if (mask.isEmpty) message.decoratedContent() else mask.applyWithFormatting(message.signedContent()) ?: return null
        //?} else {
        /*val content: Component = if (mask.isEmpty) message.serverContent() else mask.apply(message.signedContent()) ?: return null
        *///?}
        return ClientboundSystemChatPacket(chatType.decorate(content), false)
    }
}
