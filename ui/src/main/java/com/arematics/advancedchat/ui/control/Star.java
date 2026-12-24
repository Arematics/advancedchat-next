package com.arematics.advancedchat.ui.control;

import java.util.List;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.ui.Colors;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

/** Marks a favorite. */
class Star extends Pressable {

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
    private final Runnable onPress;
    private final Glide pointed;
    private boolean marked;

    Star(@NotNull Theme theme, int size, boolean marked, @NotNull Runnable onPress) {
        super(theme.platform(), Length.fixed(size), Length.fixed(size));
        this.theme = theme;
        this.marked = marked;
        this.onPress = onPress;
        this.pointed = new Glide(theme.platform(), false);
    }

    @Override
    void onPress() {
        marked = !marked;
        onPress.run();
    }

    @Override
    public void draw(@NotNull Frame frame) {
        UiTheme look = theme.look();
        int box = Colors.mix(pointed.towards(isPointed()), look.control() & 0xFFFFFF, look.controlPointed());
        frame.canvas().box(x(), y(), width(), height(), Theme.RADIUS, box);

        int color = marked ? look.accent() : isPointed() ? Palette.MUTED_TEXT : look.controlPointed();
        int left = x() + (width() - SHAPE.getFirst().length()) / 2;
        int top = y() + (height() - SHAPE.size()) / 2;
        for (int row = 0; row < SHAPE.size(); row++) {
            String pixels = SHAPE.get(row);
            for (int column = 0; column < pixels.length(); column++) {
                if (pixels.charAt(column) != ' ') frame.canvas().fill(left + column, top + row, 1, 1, color);
            }
        }
    }

}
