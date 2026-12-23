package com.arematics.advancedchat.ui.control;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

/** Shows the chosen one of several options and opens a list of all of them. */
public class ChoiceButton extends FlatButton {

    private static final int PADDING = 7;
    private static final int ARROW_WIDTH = 5;
    private static final int MAX_TEXT_WIDTH = 104;

    private final Theme theme;
    private final Consumer<ChoiceButton> onPress;
    private String selected;

    public ChoiceButton(
            @NotNull Theme theme,
            @NotNull List<String> options,
            @NotNull String selected,
            @NotNull Consumer<ChoiceButton> onPress
    ) {
        super(theme, Look.NORMAL, ChatText.EMPTY, widthOf(theme, options), () -> { });
        this.theme = theme;
        this.selected = selected;
        this.onPress = onPress;
    }

    private static Length widthOf(Theme theme, List<String> options) {
        int widest = options.stream().map(ChatText::of).mapToInt(theme.font()::width).max().orElse(0);
        return Length.fixed(Math.min(widest, MAX_TEXT_WIDTH) + 3 * PADDING + ARROW_WIDTH);
    }

    public @NotNull String selected() {
        return selected;
    }

    public void select(@NotNull String option) {
        selected = option;
    }

    @Override
    void onPress() {
        onPress.accept(this);
    }

    @Override
    void drawContent(@NotNull Canvas canvas) {
        String shown = theme.font().cut(selected, MAX_TEXT_WIDTH);
        canvas.label(shown, x() + PADDING, Theme.textTop(this), Palette.TEXT);

        int left = right() - PADDING - ARROW_WIDTH;
        int top = y() + height() / 2 - 1;
        for (int row = 0; row <= ARROW_WIDTH / 2; row++) {
            canvas.fill(left + row, top + row, ARROW_WIDTH - 2 * row, 1, Palette.MUTED_TEXT);
        }
    }

}
