package com.arematics.advancedchat.platform.version;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** A screen of the game that draws itself with the same methods in every version. */
public abstract class GameScreen extends Screen {

    protected GameScreen(@NotNull Component title) {
        super(title);
    }

    protected abstract void drawBackground(@NotNull GuiGraphicsExtractor graphics);

    /** @param ticks time since the last frame */
    protected abstract void drawContent(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks);

    @Override
    public final void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
        drawBackground(graphics);
    }

    @Override
    public final void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
        super.extractRenderState(graphics, mouseX, mouseY, ticks);
        drawContent(graphics, mouseX, mouseY, ticks);
    }

}
