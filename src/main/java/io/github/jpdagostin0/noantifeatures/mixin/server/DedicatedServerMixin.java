package io.github.jpdagostin0.noantifeatures.mixin.server;

import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * server_no_secure_profile: the server behaves as if enforce-secure-profile=false, whatever
 * server.properties says (players without a signing key may join and chat, and the login packet
 * tells clients that secure chat is not enforced). Read on every check, so it toggles live.
 */
@Mixin(DedicatedServer.class)
public class DedicatedServerMixin {
    @Inject(method = "enforceSecureProfile", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$noSecureProfile(CallbackInfoReturnable<Boolean> cir) {
        if (Features.SERVER_NO_SECURE_PROFILE.isActive()) cir.setReturnValue(false);
    }
}
