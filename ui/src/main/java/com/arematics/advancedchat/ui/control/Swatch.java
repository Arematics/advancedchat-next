package com.arematics.advancedchat.ui.control;

import java.util.function.IntSupplier;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

/** Shows a color. */
class Swatch extends Pressable {

    private final Theme theme;
    private final IntSupplier color;
    private final Runnable onPress;

    Swatch(@NotNull Theme theme, @NotNull IntSupplier color, @NotNull Runnable onPress) {
        super(theme.platform(), Length.fixed(Theme.CONTROL_HEIGHT), Length.fixed(Theme.CONTROL_HEIGHT));
        this.theme = theme;
        this.color = color;
        this.onPress = onPress;
    }

    @Override
    void onPress() {
        onPress.run();
    }

    @Override
    public void draw(@NotNull Frame frame) {
        int border = isPointed() ? Palette.TEXT : theme.look().controlPointed();
        theme.outlined(frame.canvas(), x(), y(), width(), height(), border, color.getAsInt());
    }

}
