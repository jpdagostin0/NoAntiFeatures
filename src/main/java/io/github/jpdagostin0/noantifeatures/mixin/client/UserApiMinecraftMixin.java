package io.github.jpdagostin0.noantifeatures.mixin.client;

import com.mojang.authlib.minecraft.UserApiService;
import io.github.jpdagostin0.noantifeatures.features.Features;
import io.github.jpdagostin0.noantifeatures.userapi.UserApiServices;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.authlib.services.FriendsService;
import io.github.jpdagostin0.noantifeatures.userapi.FriendsServices;
//?}

/**
 * ignore_chat_restrictions, bypass_global_ban, disable_profanity_filter, elyby_stub_services:
 * the client's UserApiService (and on 26.3+ its FriendsService) goes through UserApiServices.
 */
@Mixin(Minecraft.class)
public abstract class UserApiMinecraftMixin {
    //? if >=26.2 {
    @Inject(method = "createUserApiService", at = @At("HEAD"), cancellable = true)
    private static void noantifeatures$skipRemoteUserApi(CallbackInfoReturnable<UserApiService> cir) {
        UserApiService stub = UserApiServices.skipRemote();
        if (stub != null) cir.setReturnValue(stub);
    }

    @Inject(method = "createUserApiService", at = @At("RETURN"), cancellable = true)
    private static void noantifeatures$wrapUserApi(CallbackInfoReturnable<UserApiService> cir) {
        cir.setReturnValue(UserApiServices.wrap(cir.getReturnValue()));
    }
    //?} else {
    /*@Inject(method = "createUserApiService", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$skipRemoteUserApi(CallbackInfoReturnable<UserApiService> cir) {
        UserApiService stub = UserApiServices.skipRemote();
        if (stub != null) cir.setReturnValue(stub);
    }

    @Inject(method = "createUserApiService", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$wrapUserApi(CallbackInfoReturnable<UserApiService> cir) {
        cir.setReturnValue(UserApiServices.wrap(cir.getReturnValue()));
    }
    *///?}

    //? if >=1.20.3 {
    @Inject(method = "userProperties", at = @At("RETURN"), cancellable = true)
    private void noantifeatures$filterProperties(CallbackInfoReturnable<UserApiService.UserProperties> cir) {
        cir.setReturnValue(UserApiServices.filter(cir.getReturnValue()));
    }
    //?}

    //? if >=1.20.2 {

    @Inject(method = "isNameBanned", at = @At("HEAD"), cancellable = true)
    private void noantifeatures$ignoreNameBan(CallbackInfoReturnable<Boolean> cir) {
        if (Features.BYPASS_GLOBAL_BAN.isActive()) cir.setReturnValue(false);
    }
    //?}

    //? if >=26.3 {
    @ModifyExpressionValue(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/authlib/services/MinecraftServicesDiscoveryService;createFriendsService(Ljava/lang/String;)Lcom/mojang/authlib/services/FriendsService;"
        )
    )
    private FriendsService noantifeatures$wrapFriends(FriendsService original) {
        return FriendsServices.wrap(original);
    }
    //?}
}
