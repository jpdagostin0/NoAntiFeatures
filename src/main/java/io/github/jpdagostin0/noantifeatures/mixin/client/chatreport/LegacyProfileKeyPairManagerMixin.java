package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if <1.19.3 {
/*import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.util.Signer;
import net.minecraft.world.entity.player.ProfilePublicKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/^*
 * no_profile_key (1.19.1/1.19.2): the key pair is never read or fetched, and the public key is not
 * sent in the login hello packet. 1.19.2 starts the fetch while the client boots, so turning the flag
 * off later only brings the key back after a restart.
 ^/
@Mixin(ProfileKeyPairManager.class)
public class LegacyProfileKeyPairManagerMixin {
    @Inject(method = "readOrFetchProfileKeyPair", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noFetch(CallbackInfoReturnable<CompletableFuture<Optional<?>>> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(CompletableFuture.completedFuture(Optional.empty()));
    }

    @Inject(method = "preparePublicKey", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noPublicKeyData(CallbackInfoReturnable<CompletableFuture<Optional<ProfilePublicKey.Data>>> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(CompletableFuture.completedFuture(Optional.empty()));
    }

    @Inject(method = "profilePublicKey", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noPublicKey(CallbackInfoReturnable<Optional<ProfilePublicKey>> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(Optional.empty());
    }

    @Inject(method = "signer", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$noSigner(CallbackInfoReturnable<Signer> cir) {
        if (Features.NO_PROFILE_KEY.isActive()) cir.setReturnValue(null);
    }
}
*///?}
