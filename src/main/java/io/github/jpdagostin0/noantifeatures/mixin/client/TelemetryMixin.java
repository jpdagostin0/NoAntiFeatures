package io.github.jpdagostin0.noantifeatures.mixin.client;

import io.github.jpdagostin0.noantifeatures.features.Features;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.19.3 {
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.client.telemetry.TelemetryEventSender;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import net.minecraft.client.ClientTelemetryManager;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/** disable_telemetry: nothing is sent to Mojang's telemetry endpoint. */
@Mixin(ClientTelemetryManager.class)
public class TelemetryMixin {
    //? if >=1.20 {
    @Inject(method = "createEventSender", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$disableSender(CallbackInfoReturnable<TelemetryEventSender> cir) {
        if (Features.TELEMETRY.isActive()) cir.setReturnValue(TelemetryEventSender.DISABLED);
    }
    //?} else if >=1.19.3 {
    /*@Inject(method = "createWorldSessionEventSender", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$disableSender(CallbackInfoReturnable<TelemetryEventSender> cir) {
        if (Features.TELEMETRY.isActive()) cir.setReturnValue(TelemetryEventSender.DISABLED);
    }
    *///?} else {
    /*@Inject(method = {"sendWorldLoadEvent", "onDisconnect"}, at = @At("HEAD"), cancellable = true)
    private void noantifeatures$disableEvents(CallbackInfo ci) {
        if (Features.TELEMETRY.isActive()) ci.cancel();
    }
    *///?}
}
