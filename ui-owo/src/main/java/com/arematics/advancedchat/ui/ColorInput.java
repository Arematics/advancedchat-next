package com.arematics.advancedchat.ui;

import java.util.function.IntConsumer;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.ColorPickerComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.Sizing;
import org.jetbrains.annotations.NotNull;

/** Shows the color and a text box for exact values. A click on the color opens the color area and the hue bar. */
class ColorInput extends FlowLayout {

    private static final int WIDTH = 80;
    private static final int PICKER_HEIGHT = 40;
    private static final int HUE_WIDTH = 10;
    private static final int GAP = 4;
    /** Left and right together, given by owo. */
    private static final int BOX_MARGINS = 2;

    private final ColorPickerComponent picker = new ColorPickerComponent();
    private final TextBoxComponent box;
    private final IntConsumer onChange;
    private int rgb;

    ColorInput(@NotNull Theme theme, int rgb, @NotNull IntConsumer onChange) {
        super(Sizing.fixed(WIDTH), Sizing.content(), Algorithm.VERTICAL);
        this.rgb = rgb;
        this.onChange = onChange;
        this.box = new TextField(theme, Sizing.fixed(WIDTH - Theme.CONTROL_HEIGHT - GAP - BOX_MARGINS));

        picker.selectorWidth(HUE_WIDTH).selectorPadding(GAP).selectedColor(Color.ofRgb(rgb));
        picker.sizing(Sizing.fixed(WIDTH), Sizing.fixed(PICKER_HEIGHT));
        box.setMaxLength(7);
        box.text(toText(rgb));

        ButtonComponent swatch = new Swatch(theme, () -> this.rgb, this::togglePicker);
        FlowLayout row = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
        child(row.child(swatch).child(box).gap(GAP)).gap(GAP);

        picker.onChanged().subscribe(color -> picked(color.rgb() & 0xFFFFFF));
        box.onChanged().subscribe(this::typed);
    }

    /** The click is still being handled, so the content may only change afterwards. */
    private void togglePicker() {
        queue(() -> {
            if (picker.hasParent()) {
                removeChild(picker);
            } else {
                child(picker);
            }
        });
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
