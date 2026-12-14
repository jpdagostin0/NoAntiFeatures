package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if >=26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.social.PlayerOptionsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * hide_report_button (26.x): the Player Options screen (opened from Other Players / Friends) is laid
 * out without its Report button, so it is neither drawn nor clickable.
 */
@Mixin(PlayerOptionsScreen.class)
public class PlayerOptionsScreenReportMixin {
    @Shadow
    @Final
    private SpriteIconButton reportButton;

    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement noantifeatures$skipReportButton(LinearLayout layout, LayoutElement child, Operation<LayoutElement> original) {
        if (child == this.reportButton && Features.HIDE_REPORT_BUTTON.isActive()) return child;
        return original.call(layout, child);
    }
}
//?}
