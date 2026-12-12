//? if <1.19.3 {
/*package io.github.jpdagostin0.noantifeatures.mixin.server;

import net.minecraft.network.chat.OutgoingPlayerChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// The message behind both OutgoingPlayerChatMessage implementations (1.19.1-1.19.2).
@Mixin({OutgoingPlayerChatMessage.Tracked.class, OutgoingPlayerChatMessage.NotTracked.class})
public interface OutgoingPlayerChatMessageAccessor {
    @Accessor("message")
    PlayerChatMessage noantifeatures$message();
}
*///?}
