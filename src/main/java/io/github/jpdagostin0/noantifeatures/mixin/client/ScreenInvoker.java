package io.github.jpdagostin0.noantifeatures.mixin.client;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
//? if >=1.19.3 {
import net.minecraft.client.gui.components.Renderable;
//?} else
//import net.minecraft.client.gui.components.Widget;

/** Lets ElyAccountScreen add its "Ely.by account" button to the Cloth Config screen. */
@Mixin(Screen.class)
public interface ScreenInvoker {
    //? if >=1.19.3 {
    @Invoker("addRenderableWidget")
    <T extends GuiEventListener & Renderable & NarratableEntry> T noantifeatures$addRenderableWidget(T widget);
    //?} else {
    /*@Invoker("addRenderableWidget")
    <T extends GuiEventListener & Widget & NarratableEntry> T noantifeatures$addRenderableWidget(T widget);
    *///?}
}
