package com.arematics.advancedchat.ui.control;

import java.util.function.IntConsumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.ui.Colors;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.UiPlatform;
import org.jetbrains.annotations.NotNull;

/** Saturation and brightness of a color, and its hue in a bar at the side. */
class ColorArea extends Element {

    private static final int BLACK = 0xFF000000;
    private static final int MARK = 0xFFFFFFFF;
    private static final int MARK_SIZE = 3;
    private static final int HUE_WIDTH = 10;
    private static final int GAP = 4;
    private static final float LAST_HUE = 0.5e-7f;

    private final UiPlatform platform;
    private final IntConsumer onChange;
    private float hue;
    private float saturation;
    private float brightness;
    private boolean dragsHue;

    ColorArea(@NotNull UiPlatform platform, @NotNull Length wide, @NotNull Length tall, @NotNull IntConsumer onChange) {
        super(wide, tall);
        this.platform = platform;
        this.onChange = onChange;
    }

    void show(int rgb) {
        float[] parts = Colors.toHsv(rgb);
        hue = parts[0];
        saturation = parts[1];
        brightness = parts[2];
    }

    @Override
    public void draw(@NotNull Frame frame) {
        int left = x() + 1;
        int top = y() + 1;
        int scale = platform.pixelScale();
        frame.canvas().layer(left, top, 1.0 / scale, false, pixels -> drawColors(pixels, scale));

        int markTop = top + (int) ((1 - brightness) * (innerHeight() - 1) - 1);
        outline(frame.canvas(), left + (int) (saturation * areaWidth() - 1), markTop, MARK_SIZE);
        int hueTop = top + (int) ((innerHeight() - 1) * (1 - hue) - 1);
        outline(frame.canvas(), left + hueLeft() - 1, hueTop, HUE_WIDTH + 2);
    }

    private void drawColors(Canvas pixels, int scale) {
        int columns = areaWidth() * scale;
        int rows = innerHeight() * scale;
        for (int column = 0; column < columns; column++) {
            int color = Colors.fromHsv(hue, (column + 0.5f) / columns, 1);
            pixels.gradient(column, 0, 1, rows, color, BLACK);
        }
        for (int row = 0; row < rows; row++) {
            int color = Colors.fromHsv(1 - (row + 0.5f) / rows, 1, 1);
            pixels.fill(hueLeft() * scale, row, HUE_WIDTH * scale, 1, color);
        }
    }

    private void outline(Canvas canvas, int left, int top, int width) {
        canvas.fill(left, top, width, 1, MARK);
        canvas.fill(left, top + MARK_SIZE - 1, width, 1, MARK);
        canvas.fill(left, top + 1, 1, MARK_SIZE - 2, MARK);
        canvas.fill(left + width - 1, top + 1, 1, MARK_SIZE - 2, MARK);
    }

    @Override
    protected boolean press(@NotNull Press press) {
        dragsHue = press.x() - x() > hueLeft();
        choose(press);
        return true;
    }

    @Override
    protected void drag(@NotNull Press press, double x, double y) {
        choose(press);
    }

    private void choose(Press press) {
        float right = (float) Math.clamp(press.x() - x() - 1, 0, width() - 2);
        float up = 1 - (float) Math.clamp(press.y() - y() - 1, 0, innerHeight()) / innerHeight();
        if (dragsHue) {
            hue = up;
        } else {
            saturation = Math.min(1, right / areaWidth());
            brightness = up;
        }
        onChange.accept(Colors.fromHsv(Math.max(0, hue - LAST_HUE), saturation, brightness) & 0xFFFFFF);
    }

    private int innerHeight() {
        return height() - 2;
    }

    private int areaWidth() {
        return hueLeft() - GAP;
    }

    private int hueLeft() {
        return width() - 2 - HUE_WIDTH;
    }

    @Override
    protected boolean canFocus() {
        return true;
    }

    @Override
    protected @NotNull Cursor cursor() {
        return Cursor.MOVE;
    }

}
