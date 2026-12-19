package com.arematics.advancedchat.ui;

import java.util.List;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Marks an entry of a list as a favorite. It is drawn, since the star of the font is blurry. */
class Star extends FlatButton {

    private static final List<String> SHAPE = List.of(
            "    #    ",
            "    #    ",
            "   ###   ",
            "#########",
            " ####### ",
            "  #####  ",
            "  #####  ",
            " ### ### ",
            " #     # "
    );

    private final Theme theme;
    private boolean marked;

    Star(@NotNull Theme theme, int size, boolean marked, @NotNull Runnable onPress) {
        super(theme, Look.QUIET, Component.empty(), button -> {
            Star star = (Star) button;
            star.marked = !star.marked;
            onPress.run();
        });
        this.theme = theme;
        this.marked = marked;
        sizing(Sizing.fixed(size));
    }

    @Override
    void drawText(@NotNull GuiGraphicsExtractor graphics) {
        int color = marked ? theme.look().accent() : theme.look().controlPointed();
        if (!marked && isHovered) color = Palette.MUTED_TEXT;

        int left = getX() + (width - SHAPE.getFirst().length()) / 2;
        int top = getY() + (height - SHAPE.size()) / 2;
        for (int row = 0; row < SHAPE.size(); row++) {
            String pixels = SHAPE.get(row);
            for (int column = 0; column < pixels.length(); column++) {
                if (pixels.charAt(column) == ' ') continue;
                graphics.fill(left + column, top + row, left + column + 1, top + row + 1, color);
            }
        }
    }

}
