package com.arematics.advancedchat.ui;

import java.util.function.IntConsumer;
import io.wispforest.owo.ui.component.ColorPickerComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.Sizing;
import org.jetbrains.annotations.NotNull;

/** Color area and hue bar with a text box for exact values. Both always show the same color. */
class ColorInput extends FlowLayout {

    private static final int WIDTH = 80;
    /** Its border is drawn outside of its width. */
    private static final int BOX_WIDTH = WIDTH - 2;
    private static final int PICKER_HEIGHT = 40;
    private static final int HUE_WIDTH = 10;
    private static final int GAP = 2;

    private final ColorPickerComponent picker = new ColorPickerComponent();
    private final TextBoxComponent box = UIComponents.textBox(Sizing.fixed(BOX_WIDTH));
    private final IntConsumer onChange;
    private int rgb;

    ColorInput(int rgb, @NotNull IntConsumer onChange) {
        super(Sizing.fixed(WIDTH), Sizing.content(), Algorithm.VERTICAL);
        this.rgb = rgb;
        this.onChange = onChange;

        picker.selectorWidth(HUE_WIDTH).selectorPadding(GAP).selectedColor(Color.ofRgb(rgb));
        picker.sizing(Sizing.fixed(WIDTH), Sizing.fixed(PICKER_HEIGHT));
        box.setMaxLength(7);
        box.text(toText(rgb));
        child(box).child(picker).gap(GAP);

        picker.onChanged().subscribe(color -> picked(color.rgb() & 0xFFFFFF));
        box.onChanged().subscribe(this::typed);
    }

    private void picked(int color) {
        if (color == rgb) return;

        rgb = color;
        box.text(toText(color));
        onChange.accept(color);
    }

    private void typed(String text) {
        if (!text.matches("#[0-9a-fA-F]{6}")) return;

        int color = Integer.parseInt(text.substring(1), 16);
        if (color == rgb) return;

        rgb = color;
        picker.selectedColor(Color.ofRgb(color));
        onChange.accept(color);
    }

    private String toText(int color) {
        return String.format("#%06X", color);
    }

}
