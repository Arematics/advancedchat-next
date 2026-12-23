package com.arematics.advancedchat.ui.control;

import java.util.function.IntConsumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.KeyPress;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import org.jetbrains.annotations.NotNull;

/** Chooses a whole number. Writes it at its left side, where {@link #valueWidth} has to stay free. */
public class StepSlider extends Element {

    private static final int HEIGHT = 20;
    private static final int TRACK_HEIGHT = 4;
    private static final int KNOB = 8;
    private static final int VALUE_GAP = 6;
    private static final double KEY_SHARE = 0.05;

    private final Theme theme;
    private final int minimum;
    private final int step;
    private final int steps;
    private final IntConsumer onChange;
    private double share;

    public StepSlider(
            @NotNull Theme theme,
            int width,
            int minimum,
            int maximum,
            int step,
            int value,
            @NotNull IntConsumer onChange
    ) {
        super(Length.fixed(width), Length.fixed(HEIGHT));
        this.theme = theme;
        this.minimum = minimum;
        this.step = step;
        this.steps = Math.max(1, (maximum - minimum) / step);
        this.onChange = onChange;
        this.share = (double) ((value - minimum) / step) / steps;
    }

    public static int valueWidth(@NotNull Theme theme, int maximum) {
        return theme.font().width(ChatText.of(Integer.toString(maximum))) + VALUE_GAP;
    }

    public int value() {
        return minimum + (int) Math.round(share * steps) * step;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        Canvas canvas = frame.canvas();
        ChatText written = ChatText.of(Integer.toString(value()));
        canvas.label(written, x() - VALUE_GAP - theme.font().width(written), Theme.textTop(this), Palette.TEXT);

        int top = y() + (height() - TRACK_HEIGHT) / 2;
        int knob = (int) (share * (width() - KNOB));
        canvas.box(x(), top, width(), TRACK_HEIGHT, TRACK_HEIGHT / 2, theme.look().control());
        canvas.box(x(), top, knob + KNOB / 2, TRACK_HEIGHT, TRACK_HEIGHT / 2, theme.look().accent());
        int color = isPointed() ? 0xFFFFFFFF : Palette.TEXT;
        canvas.box(x() + knob, y() + (height() - KNOB) / 2, KNOB, KNOB, KNOB / 2, color);
    }

    @Override
    protected boolean press(@NotNull Press press) {
        if (!press.left()) return false;

        moveKnob(press);
        return true;
    }

    @Override
    protected void drag(@NotNull Press press, double x, double y) {
        if (press.left()) moveKnob(press);
    }

    @Override
    protected void release(@NotNull Press press) {
        if (press.left()) theme.platform().playClick();
    }

    @Override
    protected boolean key(@NotNull KeyPress press) {
        if (press.key() != KeyPress.Key.LEFT && press.key() != KeyPress.Key.RIGHT) return false;

        long current = Math.round(share * steps);
        long change = Math.max(1, Math.round(steps * KEY_SHARE));
        setShare((double) (current + (press.key() == KeyPress.Key.LEFT ? -change : change)) / steps);
        return true;
    }

    private void moveKnob(Press press) {
        setShare((press.x() - x() - KNOB / 2.0) / (width() - KNOB));
    }

    private void setShare(double changed) {
        int before = value();
        share = Math.clamp(changed, 0, 1);
        if (value() != before) onChange.accept(value());
    }

    @Override
    protected boolean canFocus() {
        return true;
    }

    @Override
    protected @NotNull Cursor cursor() {
        return Cursor.MOVE;
    }

}
