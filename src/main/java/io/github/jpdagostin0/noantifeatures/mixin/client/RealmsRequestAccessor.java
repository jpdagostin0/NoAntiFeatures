package io.github.jpdagostin0.noantifeatures.mixin.client;

import com.mojang.realmsclient.client.Request;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** elyby_realms: lets RealmsClientMixin see which Realms endpoint a request is for. */
@Mixin(Request.class)
public interface RealmsRequestAccessor {
    @Accessor("url")
    String noantifeatures$getUrl();
}
