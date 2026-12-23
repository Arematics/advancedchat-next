package com.arematics.advancedchat.platform.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsInvoker {

    /** Shows what a text says when the player points at it. */
    @Invoker("componentHoverEffect")
    void advancedchat$explain(Font font, Style style, int mouseX, int mouseY);

}
