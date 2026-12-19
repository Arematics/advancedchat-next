package com.arematics.advancedchat.ui;

import java.util.function.IntSupplier;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Button that shows a color. */
class Swatch extends FlatButton {

    private final Theme theme;
    private final IntSupplier color;

    Swatch(@NotNull Theme theme, @NotNull IntSupplier color, @NotNull Runnable onPress) {
        super(theme, Look.NORMAL, Component.empty(), ignored -> onPress.run());
        this.theme = theme;
        this.color = color;
        sizing(Sizing.fixed(Theme.CONTROL_HEIGHT));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int border = isHovered ? Palette.TEXT : theme.look().controlPointed();
        theme.outlined(graphics, getX(), getY(), width, height, border, 0xFF000000 | color.getAsInt());
    }

}
