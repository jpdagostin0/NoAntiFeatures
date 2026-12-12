package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if >=1.19.3 {
import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.multiplayer.AccountProfileKeyPairManager;
import net.minecraft.world.entity.player.ProfileKeyPair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * no_profile_key (1.19.3+): the account never reads, fetches (Mojang's /player/certificates) or
 * hands out its chat signing key pair, so no chat session is ever sent to a server.
 */
@Mixin(AccountProfileKeyPairManager.class)
public class AccountProfileKeyPairManagerMixin {
    @Inject(method = "prepareKeyPair", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noKeyPair(CallbackInfoReturnable<CompletableFuture<Optional<ProfileKeyPair>>> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(CompletableFuture.completedFuture(Optional.empty()));
    }

    @Inject(method = "shouldRefreshKeyPair", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noRefresh(CallbackInfoReturnable<Boolean> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(false);
    }
}
//?}
