package io.github.jpdagostin0.noantifeatures.mixin.client;

//? if >=1.21 {
import com.mojang.realmsclient.RealmsAvailability;
import io.github.jpdagostin0.noantifeatures.realms.ElyRealms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * elyby_realms: with an Ely.by session the Realms menu is always available (vanilla answers
 * "invalid session" for non-Microsoft accounts before asking the service). Older versions check
 * through RealmsClient only, which RealmsClientMixin already answers.
 */
@Mixin(RealmsAvailability.class)
public class RealmsAvailabilityMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private static void noantifeatures$available(CallbackInfoReturnable<CompletableFuture<RealmsAvailability.Result>> cir) {
        if (ElyRealms.takeover()) {
            cir.setReturnValue(CompletableFuture.completedFuture(new RealmsAvailability.Result(RealmsAvailability.Type.SUCCESS)));
        }
    }
}
//?}
