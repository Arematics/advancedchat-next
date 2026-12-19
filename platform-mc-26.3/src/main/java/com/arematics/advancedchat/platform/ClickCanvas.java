package com.arematics.advancedchat.platform;

import java.util.UUID;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;
import net.minecraft.client.gui.ActiveTextCollector;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3x2f;

/** Draws nothing. It only tells vanilla where which text is, so clicks are found exactly where the text is shown. */
class ClickCanvas implements Canvas {

    private final ActiveTextCollector texts;
    private final TextConverter converter;

    ClickCanvas(@NotNull ActiveTextCollector texts, @NotNull TextConverter converter) {
        this.texts = texts;
        this.converter = converter;
    }

    @Override
    public void text(@NotNull ChatText text, int x, int y, int argb) {
        texts.accept(x, y, converter.toComponent(text));
    }

    @Override
    public void label(@NotNull String text, int x, int y, int argb) {
    }

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
    }

    @Override
    public void indicator(@NotNull NativeHandle indicator, int x, int y, int width, int height, float opacity) {
    }

    @Override
    public void box(int x, int y, int width, int height, int radius, int argb) {
    }

    @Override
    public void head(@NotNull UUID player, int x, int y, int size, float opacity) {
    }

    @Override
    public void picture(@NotNull Picture picture, int x, int y, int width, int height) {
    }

    @Override
    public void layer(double x, double y, double scale, boolean pointed, @NotNull Consumer<Canvas> drawing) {
        // Text covered by another window cannot be clicked
        if (!pointed) return;

        ActiveTextCollector.Parameters previous = texts.defaultParameters();
        Matrix3x2f pose = new Matrix3x2f(previous.pose())
                .translate((float) x, (float) y)
                .scale((float) scale, (float) scale);
        texts.defaultParameters(previous.withPose(pose));
        try {
            drawing.accept(this);
        } finally {
            texts.defaultParameters(previous);
        }
    }

    @Override
    public void clipped(int x, int y, int width, int height, @NotNull Runnable drawing) {
        drawing.run();
    }

}
