package io.github.jpdagostin0.noantifeatures.mixin.client;

import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.dto.RealmsServer;
import io.github.jpdagostin0.noantifeatures.realms.ElyRealms;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** elyby_realms: "Play" on an advertised server connects straight to its address. */
@Mixin(RealmsMainScreen.class)
public class RealmsMainScreenMixin {
    //? if >=1.21 {
    @Inject(method = "play(Lcom/mojang/realmsclient/dto/RealmsServer;Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"), cancellable = true)
    private static void noantifeatures$playAdvert(RealmsServer server, Screen cancelScreen, boolean skipCompatibility, CallbackInfo ci) {
        if (ElyRealms.play(server, cancelScreen)) ci.cancel();
    }
    //?} else {
    /*@Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$playAdvert(RealmsServer server, Screen parent, CallbackInfo ci) {
        if (ElyRealms.play(server, parent)) ci.cancel();
    }
    *///?}
}
