package com.arematics.advancedchat.ui.control;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.ui.Colors;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

public class Switch extends Pressable {

    private static final int WIDTH = 22;
    private static final int HEIGHT = 12;
    private static final int KNOB = 8;
    private static final int GAP = 5;

    private final Theme theme;
    private final ChatText text;
    private final Consumer<Boolean> onChange;
    private final Glide glide;
    private boolean on;

    public Switch(@NotNull Theme theme, @NotNull ChatText text, boolean on, @NotNull Consumer<Boolean> onChange) {
        super(theme.platform(), widthOf(theme, text), Length.fixed(Theme.CONTROL_HEIGHT));
        this.theme = theme;
        this.text = text;
        this.on = on;
        this.onChange = onChange;
        this.glide = new Glide(theme.platform(), on);
    }

    private static Length widthOf(Theme theme, ChatText text) {
        int width = theme.font().width(text);
        return Length.fixed(WIDTH + (width == 0 ? 0 : GAP + width));
    }

    @Override
    void onPress() {
        on = !on;
        onChange.accept(on);
    }

    @Override
    protected @NotNull Cursor cursor() {
        return Cursor.HAND;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        UiTheme look = theme.look();
        float progress = glide.towards(on);
        int top = y() + (height() - HEIGHT) / 2;
        int margin = (HEIGHT - KNOB) / 2;
        int off = isPointed() ? look.controlPointed() : look.control();
        int knob = x() + margin + Math.round(progress * (WIDTH - 2 * margin - KNOB));
        Canvas canvas = frame.canvas();
        canvas.box(x(), top, WIDTH, HEIGHT, HEIGHT / 2, Colors.mix(progress, off, look.accent()));
        canvas.box(knob, top + margin, KNOB, KNOB, KNOB / 2, Colors.mix(progress, Palette.MUTED_TEXT, 0xFFFFFFFF));
        canvas.label(text, x() + WIDTH + GAP, Theme.textTop(this), Palette.TEXT);
    }

}
