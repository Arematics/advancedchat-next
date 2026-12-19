package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.ui.Palette;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;

class TextField extends TextBoxComponent {

    /** Left and right, given by the text box of the game. */
    private static final int PADDING = 4;

    private final Theme theme;
    private boolean drawing;

    TextField(@NotNull Theme theme, @NotNull Sizing width) {
        super(width);
        this.theme = theme;
        verticalSizing(Sizing.fixed(Theme.CONTROL_HEIGHT));
        setTextShadow(false);
        setTextColor(Palette.TEXT);
    }

    /**
     * @param value of this text box
     * @return what the player means with it
     */
    @NotNull String written(@NotNull String value) {
        return value;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int border = isFocused() ? theme.look().accent() : isHovered() ? theme.look().controlPointed() : theme.look().outline();
        // owo leaves one pixel on each side for the border of the game
        theme.outlined(graphics, getX() - 1, getY() - 1, width + 2, height + 2, border, theme.look().field());

        drawing = true;
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);
        drawing = false;
    }

    /** Only while drawing, since this is what decides whether the game draws its own border. */
    @Override
    public boolean isBordered() {
        return !drawing && super.isBordered();
    }

    @Override
    public int getInnerWidth() {
        return width - 2 * PADDING;
    }

}
