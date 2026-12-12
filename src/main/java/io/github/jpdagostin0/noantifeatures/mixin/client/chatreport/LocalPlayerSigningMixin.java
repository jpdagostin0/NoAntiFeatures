package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if <1.19.3 {
/*import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.ArgumentSignatures;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * no_chat_signing (1.19.1/1.19.2): chat and command arguments go out with vanilla's unsigned
 * placeholders, exactly as when the account has no key; the signed message chain is never advanced.
 ^/
@Mixin(LocalPlayer.class)
public class LocalPlayerSigningMixin {
    @Inject(method = "signMessage", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$unsignedChat(CallbackInfoReturnable<MessageSignature> cir) {
        if (Features.NO_CHAT_SIGNING.isActive()) cir.setReturnValue(MessageSignature.EMPTY);
    }

    @Inject(method = "signCommandArguments", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$unsignedCommand(CallbackInfoReturnable<ArgumentSignatures> cir) {
        if (Features.NO_CHAT_SIGNING.isActive()) cir.setReturnValue(ArgumentSignatures.EMPTY);
    }
}
*///?}
