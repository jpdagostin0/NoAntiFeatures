//? if <1.19.3 {
/*package io.github.jpdagostin0.noantifeatures.mixin.server;

import io.github.jpdagostin0.noantifeatures.server.ServerChat;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.OutgoingPlayerChatMessage;
import net.minecraft.network.chat.SignedMessageHeader;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// server_strip_signatures / lan_strip_signatures (1.19.1-1.19.2): player chat goes out as a system
// message and the signed headers broadcast to everyone else are dropped. Cancelling before
// OutgoingPlayerChatMessage.sendToPlayer also skips the pending-acknowledgement tracking.
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Shadow
    public ServerGamePacketListenerImpl connection;

    @Shadow
    private boolean acceptsChatMessages() {
        throw new AssertionError();
    }

    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$sendAsSystem(OutgoingPlayerChatMessage message, boolean filtered, ChatType.Bound chatType, CallbackInfo ci) {
        if (!ServerChat.shouldStrip()) return;
        ci.cancel();
        if (!acceptsChatMessages()) return;
        ClientboundSystemChatPacket packet = ServerChat.asSystemMessage((message instanceof OutgoingPlayerChatMessage.Tracked ? ((TrackedChatMessageAccessor) message).noantifeatures$message() : ((NotTrackedChatMessageAccessor) message).noantifeatures$message()).filter(filtered), chatType);
        if (packet != null) connection.send(packet);
    }

    @Inject(method = "sendChatHeader", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$dropHeader(SignedMessageHeader header, MessageSignature signature, byte[] bodyDigest, CallbackInfo ci) {
        if (ServerChat.shouldStrip()) ci.cancel();
    }
}
*///?}
