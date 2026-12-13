//? if <1.19.3 {
/*package io.github.jpdagostin0.noantifeatures.mixin.server;

import net.minecraft.network.chat.OutgoingPlayerChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// One accessor per class: Loom maps `message` to a different intermediary name in each (1.19.1-1.19.2).
@Mixin(OutgoingPlayerChatMessage.NotTracked.class)
public interface NotTrackedChatMessageAccessor {
    @Accessor("message")
    PlayerChatMessage noantifeatures$message();
}
*///?}
