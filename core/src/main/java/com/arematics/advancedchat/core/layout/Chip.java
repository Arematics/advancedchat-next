package com.arematics.advancedchat.core.layout;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A short text on a round background, for example a number of unread messages. */
record Chip(@NotNull String text, int width) {

    static final int HEIGHT = 9;

    private static final int MOST = 99;
    private static final int PADDING = 3;

    static @NotNull Chip of(@NotNull String text, @NotNull TextMeasurer measurer) {
        // Every character ends with an empty column, which would move the text out of the middle
        int textWidth = Math.max(1, measurer.width(text, TextStyle.EMPTY) - 1);
        return new Chip(text, Math.max(HEIGHT, textWidth + 2 * PADDING));
    }

    /** @return null for nothing to count */
    static @Nullable Chip ofCount(int count, @NotNull TextMeasurer measurer) {
        return count == 0 ? null : of(countText(count), measurer);
    }

    static @NotNull String countText(int count) {
        return count > MOST ? MOST + "+" : Integer.toString(count);
    }

    void draw(@NotNull Canvas canvas, int x, int y, @NotNull UiTheme theme) {
        canvas.box(x, y, width, HEIGHT, HEIGHT / 2, theme.accent());
        canvas.label(text, x + PADDING, y + 1, theme.onAccent());
    }

}
