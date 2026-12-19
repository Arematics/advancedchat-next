package com.arematics.advancedchat.ui;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Shows the chosen option and an arrow. It is as wide as the longest option, so it keeps its size. */
class ChoiceButton extends FlatButton {

    private static final int PADDING = 7;
    private static final int ARROW_WIDTH = 5;

    ChoiceButton(
            @NotNull Theme theme,
            @NotNull List<String> options,
            @NotNull String selected,
            @NotNull Consumer<ButtonComponent> onPress
    ) {
        super(theme, Look.NORMAL, Component.literal(selected), onPress);
        int widest = options.stream().mapToInt(font()::width).max().orElse(0);
        horizontalSizing(Sizing.fixed(widest + 3 * PADDING + ARROW_WIDTH));
    }

    @Override
    void drawText(@NotNull GuiGraphicsExtractor graphics) {
        graphics.text(font(), getMessage(), getX() + PADDING, textTop(), Palette.TEXT, false);

        int left = getX() + width - PADDING - ARROW_WIDTH;
        int top = getY() + height / 2 - 1;
        for (int row = 0; row <= ARROW_WIDTH / 2; row++) {
            graphics.fill(left + row, top + row, left + ARROW_WIDTH - row, top + row + 1, Palette.MUTED_TEXT);
        }
    }

}
