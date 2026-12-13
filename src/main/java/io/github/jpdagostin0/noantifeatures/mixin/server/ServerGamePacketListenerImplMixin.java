//? if >=1.19.3 {
package io.github.jpdagostin0.noantifeatures.mixin.server;

import io.github.jpdagostin0.noantifeatures.server.ServerChat;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * server_strip_signatures / lan_strip_signatures (1.19.3+): every player chat message (chat, /msg,
 * /me, /say, team chat) is sent as a system message. Cancelling here, before vanilla's send, also
 * skips the signature cache and the pending-acknowledgement tracking, so clients that never see the
 * signed message are not kicked for failing to acknowledge it.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Inject(method = "sendPlayerChatMessage", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$sendAsSystem(PlayerChatMessage message, ChatType.Bound chatType, CallbackInfo ci) {
        if (!ServerChat.shouldStrip()) return;
        ci.cancel();
        ClientboundSystemChatPacket packet = ServerChat.asSystemMessage(message, chatType);
        if (packet != null) ((ServerGamePacketListenerImpl) (Object) this).send(packet);
    }
}
//?}
