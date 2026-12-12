package io.github.jpdagostin0.noantifeatures.mixin.client.chatreport;

//? if <26.1 {
/*import io.github.jpdagostin0.noantifeatures.client.chat.ReportButtons;
import io.github.jpdagostin0.noantifeatures.features.Features;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* hide_report_button: the pause menu's "Player Reporting" entry is relabelled "Social Interactions". ^/
@Mixin(PauseScreen.class)
public class PauseScreenReportMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void noantifeatures$relabelPlayerReporting(CallbackInfo ci) {
        if (Features.HIDE_REPORT_BUTTON.isActive()) ReportButtons.relabelPauseMenu(((Screen) (Object) this).children());
    }
}
*///?}
