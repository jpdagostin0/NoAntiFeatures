//? if >=1.19.4 {
package io.github.jpdagostin0.noantifeatures.mixin.server;

import com.mojang.serialization.Codec;
import io.github.jpdagostin0.noantifeatures.server.StatusAdvertiser;
import net.minecraft.network.protocol.status.ServerStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * server_advertise_no_reports (1.19.4+): the status codec is wrapped before anything reads it, so
 * the status response gains preventsChatReports=true and enforcesSecureChat=false while the flag
 * is on. Decoding (the client side of the same class) is untouched.
 */
@Mixin(ServerStatus.class)
public abstract class ServerStatusMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<ServerStatus> CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void noantifeatures$wrapCodec(CallbackInfo ci) {
        CODEC = StatusAdvertiser.wrap(CODEC);
    }
}
//?}
