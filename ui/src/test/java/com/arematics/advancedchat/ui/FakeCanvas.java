package com.arematics.advancedchat.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;

public class FakeCanvas implements Canvas {

    public final List<String> texts = new ArrayList<>();
    public final List<Integer> boxes = new ArrayList<>();
    public final List<Integer> outlines = new ArrayList<>();

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        if (width == 1 || height == 1) outlines.add(argb);
    }

    @Override
    public void gradient(int x, int y, int width, int height, int top, int bottom) {
    }

    @Override
    public void text(ChatText text, int x, int y, int argb) {
        texts.add(text.plain());
    }

    @Override
    public void label(ChatText text, int x, int y, int argb) {
        texts.add(text.plain());
    }

    @Override
    public void indicator(NativeHandle indicator, int x, int y, int width, int height, float opacity) {
    }

    @Override
    public void box(int x, int y, int width, int height, int radius, int argb) {
        boxes.add(argb);
    }

    @Override
    public void head(UUID player, int x, int y, int size, float opacity) {
    }

    @Override
    public void picture(Picture picture, int x, int y, int width, int height) {
        texts.add("picture");
    }

    @Override
    public void layer(double x, double y, double scale, boolean pointed, Consumer<Canvas> drawing) {
        drawing.accept(this);
    }

    @Override
    public void clipped(int x, int y, int width, int height, Runnable drawing) {
        drawing.run();
    }

}
