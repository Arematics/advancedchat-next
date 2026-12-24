package com.arematics.advancedchat.ui.control;

import java.util.function.IntConsumer;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.ui.Flow;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.TextBox;
import org.jetbrains.annotations.NotNull;

/** A color as text, and an area to choose it that opens on demand. */
public class ColorInput extends Flow {

    private static final int WIDTH = 80;
    private static final int AREA_HEIGHT = 40;
    private static final int GAP = 4;
    private static final int FIELD_MARGINS = 2;
    private static final int TEXT_LENGTH = 7;

    private final ColorArea area;
    private final TextField field;
    private final IntConsumer onChange;
    private int rgb;

    public ColorInput(@NotNull Theme theme, int rgb, @NotNull IntConsumer onChange) {
        super(Direction.COLUMN, Length.fixed(WIDTH), Length.content(), GAP);
        this.rgb = rgb;
        this.onChange = onChange;
        this.area = new ColorArea(theme.platform(), Length.fixed(WIDTH), Length.fixed(AREA_HEIGHT), this::picked);
        area.show(rgb);
        this.field = new TextField(
                theme, Length.fixed(WIDTH - Theme.CONTROL_HEIGHT - GAP - FIELD_MARGINS), toText(rgb),
                new TextBox.Setup(TEXT_LENGTH, "", false, this::typed)
        );
        Swatch swatch = new Swatch(theme, () -> this.rgb, () -> root().queue(this::toggleArea));
        swatch.setMargins(new Insets(0, FIELD_MARGINS, 0, 0));
        add(new Flow(Direction.ROW, Length.content(), Length.content(), GAP).add(swatch).add(field));
    }

    private void toggleArea() {
        if (area.parent() == null) {
            add(area);
        } else {
            remove(area);
        }
    }

    private void picked(int color) {
        if (color == rgb) return;

        rgb = color;
        field.setText(toText(color));
        onChange.accept(color);
    }

    private void typed(String text) {
        if (!text.matches("#[0-9a-fA-F]{6}")) return;

        int color = Integer.parseInt(text.substring(1), 16);
        if (color == rgb) return;

        rgb = color;
        area.show(color);
        onChange.accept(color);
    }

    private static String toText(int color) {
        return String.format("#%06X", color);
    }

}
