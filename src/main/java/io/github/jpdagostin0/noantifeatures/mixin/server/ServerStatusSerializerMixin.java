//? if <1.19.4 {
/*package io.github.jpdagostin0.noantifeatures.mixin.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import io.github.jpdagostin0.noantifeatures.server.StatusAdvertiser;
import net.minecraft.network.protocol.status.ServerStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Type;

// server_advertise_no_reports (1.19.1-1.19.3): the Gson status serializer adds the fields.
@Mixin(ServerStatus.Serializer.class)
public abstract class ServerStatusSerializerMixin {
    @Inject(method = "serialize(Lnet/minecraft/network/protocol/status/ServerStatus;Ljava/lang/reflect/Type;Lcom/google/gson/JsonSerializationContext;)Lcom/google/gson/JsonElement;", at = @At("RETURN"))
    private void noantifeatures$advertise(ServerStatus status, Type type, JsonSerializationContext context, CallbackInfoReturnable<JsonElement> cir) {
        if (cir.getReturnValue() instanceof JsonObject json) StatusAdvertiser.advertise(json);
    }
}
*///?}
