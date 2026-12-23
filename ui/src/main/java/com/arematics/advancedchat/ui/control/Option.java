package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import org.jetbrains.annotations.NotNull;

/** One option of an {@link OptionMenu}. */
public class Option extends Element {

    static final Insets PADDING = new Insets(4, 4, 7, 7);

    private static final int POINTED = 0x44FFFFFF;

    private final Theme theme;
    private final String name;
    private final boolean isSelected;
    private final Runnable onChoose;

    Option(@NotNull Theme theme, @NotNull String name, boolean isSelected, int textWidth, @NotNull Runnable onChoose) {
        super(Length.fixed(textWidth), Length.fixed(theme.font().lineHeight()));
        this.theme = theme;
        this.name = name;
        this.isSelected = isSelected;
        this.onChoose = onChoose;
        setMargins(PADDING);
    }

    public @NotNull String name() {
        return name;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        if (contains(frame.mouseX(), frame.mouseY())) {
            frame.canvas().fill(
                    x() - PADDING.left(), y() - PADDING.top(),
                    width() + PADDING.horizontal(), height() + PADDING.vertical(), POINTED
            );
        }
        int color = isSelected ? theme.look().accent() : Palette.TEXT;
        frame.canvas().layer(0, 1.0 / theme.platform().pixelScale(), 1, false, canvas ->
                canvas.label(name, x(), y(), color));
    }

    @Override
    protected boolean press(@NotNull Press press) {
        onChoose.run();
        theme.platform().playClick();
        return true;
    }

    @Override
    protected @NotNull Cursor cursor() {
        return Cursor.HAND;
    }

}
