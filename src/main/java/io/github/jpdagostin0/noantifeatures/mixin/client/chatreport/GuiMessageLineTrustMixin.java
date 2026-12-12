package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

import io.github.jpdagostin0.noantifeatures.client.chat.ChatIndicators;
import io.github.jpdagostin0.noantifeatures.features.Features;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
//?} else {
/*import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
*///?}

/**
 * hide_trust_indicators: the wrapped chat lines the chat HUD draws; see {@link GuiMessageTrustMixin}.
 */
@Mixin(GuiMessage.Line.class)
public class GuiMessageLineTrustMixin {
    @Inject(method = "tag", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$hideTrustTag(CallbackInfoReturnable<GuiMessageTag> cir) {
        GuiMessageTag tag = cir.getReturnValue();
        if (tag != null && ChatIndicators.isTrustIndicator(tag.logTag()) && Features.HIDE_TRUST_INDICATORS.isActive()) {
            cir.setReturnValue(null);
        }
    }
}
