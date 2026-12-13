package io.github.jpdagostin0.noantifeatures.paper.chat

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListener
import com.github.retrooper.packetevents.event.PacketReceiveEvent
import com.github.retrooper.packetevents.event.PacketSendEvent
import com.github.retrooper.packetevents.manager.server.ServerVersion
import com.github.retrooper.packetevents.protocol.chat.ChatType
import com.github.retrooper.packetevents.protocol.chat.filter.FilterMask
import com.github.retrooper.packetevents.protocol.chat.filter.FilterMaskType
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_19_1
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_19_3
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.wrapper.login.client.WrapperLoginClientLoginStart
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage
import com.github.retrooper.packetevents.wrapper.status.server.WrapperStatusServerResponse
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.realms.RealmStatus
import net.kyori.adventure.text.Component

/**
 * PacketEvents side of the Paper chat features.
 *
 * - server_strip_signatures: outgoing player chat is re-sent as a system chat message (decorated
 *   with its chat type the way the client would have), and the 1.19.1-1.19.2 signed headers are
 *   dropped. While the server does not enforce secure profiles, the client's chat session (1.19.3+)
 *   or login key (1.19.1-1.19.2) is dropped too, so the server never signs or tracks relayed chat;
 *   otherwise Paper would wait for acknowledgements of messages the client never received.
 * - server_advertise_no_reports: the status response gains preventsChatReports=true and
 *   enforcesSecureChat=false.
 *
 * @param enforcing whether the server currently enforces secure profiles
 */
class ChatPacketListener(private val enforcing: () -> Boolean) : PacketListener {
    private val legacyChat = PacketEvents.getAPI().serverManager.version.let {
        it.isNewerThanOrEquals(ServerVersion.V_1_19_1) && it.isOlderThan(ServerVersion.V_1_19_3)
    }

    override fun onPacketSend(event: PacketSendEvent) {
        when (event.packetType) {
            PacketType.Play.Server.CHAT_MESSAGE -> if (Features.SERVER_STRIP_SIGNATURES.isActive()) sendAsSystem(event)
            PacketType.Play.Server.PLAYER_CHAT_HEADER -> if (Features.SERVER_STRIP_SIGNATURES.isActive()) event.isCancelled = true
            PacketType.Status.Server.RESPONSE ->
                if (Features.SERVER_ADVERTISE_NO_REPORTS.isActive() || Features.SERVER_REALM_INFO.isActive()) advertise(event)
            else -> {}
        }
    }

    override fun onPacketReceive(event: PacketReceiveEvent) {
        when (event.packetType) {
            PacketType.Play.Client.CHAT_SESSION_UPDATE -> if (dropIncomingSignatures()) event.isCancelled = true
            PacketType.Login.Client.LOGIN_START -> if (legacyChat && dropIncomingSignatures()) dropLoginKey(event)
            else -> {}
        }
    }

    private fun dropIncomingSignatures() = Features.SERVER_STRIP_SIGNATURES.isActive() && !enforcing()

    private fun sendAsSystem(event: PacketSendEvent) {
        val message = WrapperPlayServerChatMessage(event).message
        val decorated: Component? = when (message) {
            is ChatMessage_v1_19_3 -> {
                val content = message.unsignedChatContent.orElse(null) ?: filtered(message.plainContent, message.filterMask)
                content?.let { decorate(it, message.chatFormatting) }
            }
            is ChatMessage_v1_19_1 -> decorate(message.unsignedChatContent ?: message.chatContent, message.chatFormatting)
            else -> return
        }
        event.isCancelled = true
        if (decorated != null) event.user.sendPacket(WrapperPlayServerSystemChatMessage(false, decorated))
    }

    private fun decorate(content: Component, chatType: ChatType.Bound): Component =
        chatType.type.chatDecoration.decorate(content, chatType)

    /** Applies the server's text filter mask like vanilla does (`#` for filtered characters). */
    private fun filtered(plain: String, mask: FilterMask?): Component? = when (mask?.type) {
        null, FilterMaskType.PASS_THROUGH -> Component.text(plain)
        FilterMaskType.FULLY_FILTERED -> null
        FilterMaskType.PARTIALLY_FILTERED -> {
            val bits = mask.mask
            Component.text(String(CharArray(plain.length) { if (bits[it]) '#' else plain[it] }))
        }
    }

    private fun advertise(event: PacketSendEvent) {
        val response = WrapperStatusServerResponse(event)
        val status = response.component
        if (Features.SERVER_ADVERTISE_NO_REPORTS.isActive()) {
            status.addProperty("preventsChatReports", true)
            status.addProperty("enforcesSecureChat", false)
        }
        if (Features.SERVER_REALM_INFO.isActive()) status.add(RealmStatus.KEY, RealmStatus.block())
        response.component = status
        event.markForReEncode(true)
    }

    private fun dropLoginKey(event: PacketReceiveEvent) {
        val start = WrapperLoginClientLoginStart(event)
        if (!start.signatureData.isPresent) return
        start.setSignatureData(null)
        event.markForReEncode(true)
    }
}
