package io.github.jpdagostin0.noantifeatures.mixin.client;

import io.github.jpdagostin0.noantifeatures.features.EditionFeatures;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** bypass_global_ban (full edition only). Minecraft.isNameBanned exists from 1.20.2. */
@Mixin(Minecraft.class)
public class GlobalBanMixin {
    @Inject(method = "isNameBanned", at = @At("HEAD"), cancellable = true, require = 0)
    private void noantifeatures$ignoreNameBan(CallbackInfoReturnable<Boolean> cir) {
        if (EditionFeatures.BYPASS_GLOBAL_BAN.isActive()) cir.setReturnValue(false);
    }
}
