package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.ui.Colors;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

public class FlatButton extends Pressable {

    private static final int PADDING = 7;
    private static final int MARK_WIDTH = 2;
    private static final int MARK_HEIGHT = 8;

    private final Theme theme;
    private final Look look;
    private final ChatText text;
    private final Runnable onPress;
    private final Glide pointed;
    private int hiddenLeft;
    private int hiddenRight;

    public FlatButton(@NotNull Theme theme, @NotNull Look look, @NotNull ChatText text, @NotNull Runnable onPress) {
        this(theme, look, text, widthOf(theme, look, text), onPress);
    }

    FlatButton(
            @NotNull Theme theme,
            @NotNull Look look,
            @NotNull ChatText text,
            @NotNull Length wide,
            @NotNull Runnable onPress
    ) {
        super(theme.platform(), wide, Length.fixed(Theme.CONTROL_HEIGHT));
        this.theme = theme;
        this.look = look;
        this.text = text;
        this.onPress = onPress;
        this.pointed = new Glide(theme.platform(), false);
    }

    private static Length widthOf(Theme theme, Look look, ChatText text) {
        return isPage(look) ? Length.fill(100) : Length.fixed(theme.font().width(text) + 2 * PADDING);
    }

    /** Lets two buttons next to each other look like one. */
    public static void join(@NotNull FlatButton left, @NotNull FlatButton right) {
        left.hiddenRight = Theme.RADIUS;
        right.hiddenLeft = Theme.RADIUS;
    }

    @Override
    void onPress() {
        onPress.run();
    }

    @Override
    public void draw(@NotNull Frame frame) {
        drawBox(frame.canvas(), Colors.mix(pointed.towards(isPointed()), color(), pointedColor()));
        if (look == Look.OPEN_PAGE) {
            int top = y() + (height() - MARK_HEIGHT) / 2;
            frame.canvas().box(x() + 1, top, MARK_WIDTH, MARK_HEIGHT, 1, theme.look().accent());
        }
        drawContent(frame.canvas());
    }

    private void drawBox(Canvas canvas, int color) {
        if (hiddenLeft + hiddenRight == 0) {
            canvas.box(x(), y(), width(), height(), Theme.RADIUS, color);
            return;
        }

        int whole = width() + hiddenLeft + hiddenRight;
        canvas.clipped(x(), y(), width(), height(), () ->
                canvas.box(x() - hiddenLeft, y(), whole, height(), Theme.RADIUS, color));
    }

    void drawContent(@NotNull Canvas canvas) {
        int left = isPage(look) ? PADDING : (width() - theme.font().width(text)) / 2;
        canvas.label(text, x() + left, Theme.textTop(this), textColor());
    }

    private static boolean isPage(Look look) {
        return look == Look.PAGE || look == Look.OPEN_PAGE;
    }

    private int color() {
        return switch (look) {
            case NORMAL, OPEN_PAGE -> theme.look().control();
            case MAIN -> theme.look().accent();
            case DANGER -> Palette.DANGER_CONTROL;
            case QUIET, PAGE -> theme.look().control() & 0xFFFFFF;
        };
    }

    private int pointedColor() {
        return switch (look) {
            case MAIN -> theme.look().pointedAccent();
            case DANGER -> Palette.DANGER_POINTED;
            case PAGE -> theme.look().card();
            case NORMAL, QUIET, OPEN_PAGE -> theme.look().controlPointed();
        };
    }

    private int textColor() {
        return switch (look) {
            case MAIN -> theme.look().onAccent();
            case DANGER -> Palette.DANGER;
            case QUIET, PAGE -> Palette.MUTED_TEXT;
            case NORMAL, OPEN_PAGE -> Palette.TEXT;
        };
    }

}
