package com.arematics.advancedchat.core.config;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/** Moves everything to the right. */
record ShiftedCanvas(@NotNull Canvas canvas, int shift) implements Canvas {

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        canvas.fill(x + shift, y, width, height, argb);
    }

    @Override
    public void text(@NotNull ChatText text, int x, int y, int argb) {
        canvas.text(text, x + shift, y, argb);
    }

    @Override
    public void indicator(@NotNull NativeHandle indicator, int x, int y, int width, int height, float opacity) {
        canvas.indicator(indicator, x + shift, y, width, height, opacity);
    }

    @Override
    public void clipped(int x, int y, int width, int height, @NotNull Runnable drawing) {
        canvas.clipped(x + shift, y, width, height, drawing);
    }

}
