package com.joseapo.cobblemonpokedexscan.mixin;

import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Access to inherited Minecraft screen widget-management methods. */
@Mixin(Screen.class)
public interface ScreenWidgetAccessor {
    @Invoker("addDrawableChild")
    <T extends Element & Drawable & Selectable> T cobblemonFullPokedexScan$addWidget(T widget);

    @Invoker("remove")
    void cobblemonFullPokedexScan$removeWidget(Element widget);
}
