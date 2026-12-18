package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;

/** Valid for one frame only. */
public class GuiCanvas implements Canvas {

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final TextConverter converter;

    public GuiCanvas(@NotNull GuiGraphicsExtractor graphics, @NotNull Font font, @NotNull TextConverter converter) {
        this.graphics = graphics;
        this.font = font;
        this.converter = converter;
    }

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        graphics.fill(x, y, x + width, y + height, argb);
    }

    @Override
    public void text(@NotNull ChatText text, int x, int y, int argb) {
        graphics.text(font, converter.toComponent(text), x, y, argb);
    }

    @Override
    public void clipped(int x, int y, int width, int height, @NotNull Runnable drawing) {
        graphics.enableScissor(x, y, x + width, y + height);
        try {
            drawing.run();
        } finally {
            graphics.disableScissor();
        }
    }

}
