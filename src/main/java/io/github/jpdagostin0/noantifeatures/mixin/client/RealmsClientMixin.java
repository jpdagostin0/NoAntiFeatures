package io.github.jpdagostin0.noantifeatures.mixin.client;

import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.client.Request;
import io.github.jpdagostin0.noantifeatures.realms.ElyRealms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * elyby_realms: every Realms API call goes through RealmsClient.execute. Ely.by sessions get local
 * answers (advertised servers, "compatible", no invites) and never contact Mojang; Mojang sessions
 * keep the real service and get the advertised servers appended to the list.
 */
@Mixin(RealmsClient.class)
public class RealmsClientMixin {
    //? if >=26.4 {
    @Inject(method = "execute(Lcom/mojang/realmsclient/client/Request;Z)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$answerLocally(Request<?> request, boolean requireOkResponse, CallbackInfoReturnable<String> cir) {
        String answer = ElyRealms.answer(((RealmsRequestAccessor) request).noantifeatures$getUrl());
        if (answer != null) cir.setReturnValue(answer);
    }

    @Inject(method = "execute(Lcom/mojang/realmsclient/client/Request;Z)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$addAdverts(Request<?> request, boolean requireOkResponse, CallbackInfoReturnable<String> cir) {
        String body = cir.getReturnValue();
        String merged = ElyRealms.afterResponse(((RealmsRequestAccessor) request).noantifeatures$getUrl(), body);
        if (merged != body) cir.setReturnValue(merged);
    }
    //?} else {
    /*@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$answerLocally(Request<?> request, CallbackInfoReturnable<String> cir) {
        String answer = ElyRealms.answer(((RealmsRequestAccessor) request).noantifeatures$getUrl());
        if (answer != null) cir.setReturnValue(answer);
    }

    @Inject(method = "execute", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$addAdverts(Request<?> request, CallbackInfoReturnable<String> cir) {
        String body = cir.getReturnValue();
        String merged = ElyRealms.afterResponse(((RealmsRequestAccessor) request).noantifeatures$getUrl(), body);
        if (merged != body) cir.setReturnValue(merged);
    }
    *///?}
}
