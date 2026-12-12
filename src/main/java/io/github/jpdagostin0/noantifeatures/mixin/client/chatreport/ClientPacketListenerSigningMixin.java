package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if >=1.19.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.arguments.ArgumentSignatures;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.SignableCommand;
import net.minecraft.network.chat.SignedMessageBody;
import net.minecraft.network.chat.SignedMessageChain;
import net.minecraft.world.entity.player.ProfileKeyPair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * no_chat_signing (1.19.3+): no chat session is set up (no ServerboundChatSessionUpdatePacket, the
 * message encoder stays unsigned), and chat/command signing is skipped at send time too, so turning
 * the flag on mid-session also stops signing.
 */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerSigningMixin {
    @Inject(method = "setKeyPair", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noChatSession(ProfileKeyPair keyPair, CallbackInfo ci) {
        if (Features.NO_CHAT_SIGNING.isActive()) ci.cancel();
    }

    @WrapOperation(method = "sendChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/SignedMessageChain$Encoder;pack(Lnet/minecraft/network/chat/SignedMessageBody;)Lnet/minecraft/network/chat/MessageSignature;"))
    private MessageSignature noantifeatures$unsignedChat(SignedMessageChain.Encoder encoder, SignedMessageBody body, Operation<MessageSignature> original) {
        return Features.NO_CHAT_SIGNING.isActive() ? null : original.call(encoder, body);
    }

    @WrapOperation(method = "sendCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/arguments/ArgumentSignatures;signCommand(Lnet/minecraft/network/chat/SignableCommand;Lnet/minecraft/commands/arguments/ArgumentSignatures$Signer;)Lnet/minecraft/commands/arguments/ArgumentSignatures;"))
    private ArgumentSignatures noantifeatures$unsignedCommand(SignableCommand<?> command, ArgumentSignatures.Signer signer, Operation<ArgumentSignatures> original) {
        return Features.NO_CHAT_SIGNING.isActive() ? ArgumentSignatures.EMPTY : original.call(command, signer);
    }
}
//?}
