package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.2 {
import net.minecraft.client.gui.components.toasts.ToastManager;
//?} else {
/*import net.minecraft.client.gui.components.toasts.ToastComponent;
*///?}

/** hide_secure_chat_toast: drop the "Chat messages can't be verified" system toast. */
//? if >=1.21.2 {
@Mixin(ToastManager.class)
//?} else {
/*@Mixin(ToastComponent.class)
*///?}
public class SecureChatToastMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$hideSecureChatToast(Toast toast, CallbackInfo ci) {
        //? if >=1.20.3 {
        boolean unsecure = toast instanceof SystemToast system && system.getToken() == SystemToast.SystemToastId.UNSECURE_SERVER_WARNING;
        //?} else {
        /*boolean unsecure = toast instanceof SystemToast system && system.getToken() == SystemToast.SystemToastIds.UNSECURE_SERVER_WARNING;
        *///?}
        if (unsecure && Features.HIDE_SECURE_CHAT_TOAST.isActive()) ci.cancel();
    }
}
