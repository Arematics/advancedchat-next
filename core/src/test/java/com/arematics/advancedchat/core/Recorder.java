package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;

/** Remembers what is drawn instead of drawing it. */
public class Recorder implements Canvas {

    private final List<Double> scales = new ArrayList<>();
    private final List<String> texts = new ArrayList<>();
    private final List<Integer> textAlpha = new ArrayList<>();
    private final List<Integer> textLeft = new ArrayList<>();
    private final List<Integer> fills = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();
    private final List<UUID> heads = new ArrayList<>();
    private final List<Integer> headLeft = new ArrayList<>();

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        fills.add(argb);
    }

    @Override
    public void text(ChatText text, int x, int y, int argb) {
        texts.add(text.plain());
        textAlpha.add(argb >>> 24);
        textLeft.add(x);
    }

    @Override
    public void label(String text, int x, int y, int argb) {
        texts.add(text);
    }

    @Override
    public void indicator(NativeHandle indicator, int x, int y, int width, int height, float opacity) {
    }

    @Override
    public void box(int x, int y, int width, int height, int radius, int argb) {
        fills.add(argb);
    }

    @Override
    public void head(UUID player, int x, int y, int size, float opacity) {
        heads.add(player);
        headLeft.add(x);
    }

    @Override
    public void picture(Picture picture, int x, int y, int width, int height) {
        pictures.add(picture);
    }

    @Override
    public void clipped(int x, int y, int width, int height, Runnable drawing) {
        drawing.run();
    }

    @Override
    public void layer(double x, double y, double scale, boolean pointed, Consumer<Canvas> drawing) {
        scales.add(scale);
        drawing.accept(this);
    }

    public List<Double> scales() {
        return scales;
    }

    public List<String> texts() {
        return texts;
    }

    public List<Integer> textAlpha() {
        return textAlpha;
    }

    public List<Integer> textLeft() {
        return textLeft;
    }

    public List<Picture> pictures() {
        return pictures;
    }

    public List<UUID> heads() {
        return heads;
    }

    public List<Integer> headLeft() {
        return headLeft;
    }

    public List<Integer> fills() {
        return fills;
    }

    /** Lines are drawn from the newest to the oldest. */
    public List<String> inReadingOrder() {
        List<String> ordered = new ArrayList<>(texts);
        Collections.reverse(ordered);
        return ordered;
    }

}
