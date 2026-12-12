package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if <26.1 {
/*import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.social.PlayerEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* hide_report_button: the report button of each Social Interactions entry is hidden and inert. ^/
@Mixin(PlayerEntry.class)
public class PlayerEntryReportMixin {
    @Shadow
    private Button reportButton;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void noantifeatures$hideReportButton(CallbackInfo ci) {
        if (this.reportButton != null && Features.HIDE_REPORT_BUTTON.isActive()) {
            this.reportButton.visible = false;
            this.reportButton.active = false;
        }
    }
}
*///?}
