package com.arematics.advancedchat.ui.control;

import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Painter;
import com.arematics.advancedchat.ui.TextFont;
import com.arematics.advancedchat.ui.UiPlatform;
import org.jetbrains.annotations.NotNull;

/** Look of all controls. Asks for the colors again and again, because they may change while a screen is open. */
public record Theme(@NotNull UiPlatform platform, @NotNull Supplier<UiTheme> colors) {

    public static final int CONTROL_HEIGHT = 18;
    public static final int SCROLLBAR_WIDTH = 3;

    /** A text field has a border around it, so it is a bit larger than the other controls. */
    static final int FIELD_HEIGHT = CONTROL_HEIGHT + 2;
    static final int RADIUS = 4;

    private static final int TEXT_HEIGHT = 8;
    private static final int PANEL_RADIUS = 8;

    public @NotNull UiTheme look() {
        return colors.get();
    }

    public @NotNull TextFont font() {
        return platform.font();
    }

    public @NotNull Painter panel() {
        return (canvas, x, y, width, height) ->
                outlined(canvas, x, y, width, height, PANEL_RADIUS, look().outline(), look().background());
    }

    public @NotNull Painter card() {
        return (canvas, x, y, width, height) -> canvas.box(x, y, width, height, RADIUS, look().card());
    }

    public @NotNull Painter scrollbar() {
        return (canvas, x, y, width, height) ->
                canvas.box(x, y, width, height, SCROLLBAR_WIDTH / 2, look().controlPointed());
    }

    @NotNull Painter menu() {
        return (canvas, x, y, width, height) -> {
            int border = look().border() == null ? look().controlPointed() : look().border();
            outlined(canvas, x, y, width, height, border, look().card());
        };
    }

    void outlined(@NotNull Canvas canvas, int x, int y, int width, int height, int border, int argb) {
        outlined(canvas, x, y, width, height, RADIUS, border, argb);
    }

    private void outlined(
            Canvas canvas,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int border,
            int argb
    ) {
        canvas.box(x, y, width, height, radius, border);
        canvas.box(x + 1, y + 1, width - 2, height - 2, radius - 1, argb | 0xFF000000);
    }

    static int textTop(@NotNull Element element) {
        return element.y() + (element.height() - TEXT_HEIGHT) / 2;
    }

}
