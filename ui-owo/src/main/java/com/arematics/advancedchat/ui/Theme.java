package com.arematics.advancedchat.ui;

import java.util.function.Function;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.ui.UiTheme;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.Surface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;

/**
 * Shapes all components are made of. Nothing is drawn with the textures of the game.
 *
 * @param colors may change while a screen is open
 */
record Theme(@NotNull Function<GuiGraphicsExtractor, Canvas> canvases, @NotNull Supplier<UiTheme> colors) {

    static final int RADIUS = 4;
    static final int CONTROL_HEIGHT = 18;
    static final int TEXT_HEIGHT = 8;

    private static final int PANEL_RADIUS = 8;
    private static final int SCROLLBAR_WIDTH = 3;

    /** Asked for every frame, so open screens change with it. */
    @NotNull UiTheme look() {
        return colors.get();
    }

    void box(@NotNull GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int argb) {
        canvases.apply(graphics).box(x, y, width, height, radius, argb);
    }

    void outlined(@NotNull GuiGraphicsExtractor graphics, int x, int y, int width, int height, int border, int argb) {
        outlined(graphics, x, y, width, height, RADIUS, border, argb);
    }

    @NotNull Surface panel() {
        return (graphics, component) -> outlined(
                graphics, component.x(), component.y(), component.width(), component.height(),
                PANEL_RADIUS, look().outline(), look().background()
        );
    }

    @NotNull Surface menu() {
        return (graphics, component) -> outlined(
                graphics, component.x(), component.y(), component.width(), component.height(),
                menuBorder(), look().card()
        );
    }

    @NotNull Surface card() {
        return (graphics, component) -> box(
                graphics, component.x(), component.y(), component.width(), component.height(), RADIUS, look().card()
        );
    }

    @NotNull ScrollContainer.Scrollbar scrollbar() {
        return (graphics, x, y, width, height, trackX, trackY, trackWidth, trackHeight, time, direction, active) -> {
            if (active) box(graphics, x, y, width, height, SCROLLBAR_WIDTH / 2, look().controlPointed());
        };
    }

    /** Lies on top of controls, so it needs more contrast. */
    private int menuBorder() {
        UiTheme look = look();
        return look.border() == null ? look.controlPointed() : look.border();
    }

    int scrollbarWidth() {
        return SCROLLBAR_WIDTH;
    }

    /** The border has to be opaque below the content, so both are drawn as full boxes. */
    private void outlined(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int border,
            int argb
    ) {
        Canvas canvas = canvases.apply(graphics);
        canvas.box(x, y, width, height, radius, border);
        canvas.box(x + 1, y + 1, width - 2, height - 2, radius - 1, argb | 0xFF000000);
    }

}
