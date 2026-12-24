package com.arematics.advancedchat.ui.control;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.ui.Colors;
import com.arematics.advancedchat.ui.Container;
import com.arematics.advancedchat.ui.Flow;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.TextFont;
import org.jetbrains.annotations.NotNull;

/** A line of a list that lights up and explains itself when the player points at it. */
public class EntryRow extends Flow {

    private static final Insets PADDING = new Insets(2, 2, 8, 6);
    private static final int HINT_WIDTH = 220;
    private static final int HINT_DISTANCE = 2;
    private static final int HINT_PADDING = 5;
    private static final int LINE_GAP = 2;

    private final Theme theme;
    private final Container content;
    private final ChatText hint;

    public EntryRow(@NotNull Theme theme, @NotNull Length wide, @NotNull Container content, @NotNull ChatText hint) {
        super(Direction.ROW, wide, Length.content(), 0);
        this.theme = theme;
        this.content = content;
        this.hint = hint;
        add(new Flow(Direction.COLUMN, Length.fixed(0), Length.fixed(Theme.FIELD_HEIGHT), 0));
        add(content);
        setPadding(PADDING);
    }

    @Override
    public void draw(@NotNull Frame frame) {
        float light = contains(frame.mouseX(), frame.mouseY()) ? 0.5f : 0;
        int color = Colors.mix(light, theme.look().card(), theme.look().control());
        frame.canvas().box(x(), y(), width(), height(), Theme.RADIUS, color);
        super.draw(frame);
    }

    @Override
    protected boolean showHint(@NotNull Frame frame) {
        if (hint.spans().isEmpty() || isOnControl(frame.mouseX(), frame.mouseY())) return false;

        TextFont font = theme.font();
        List<ChatText> lines = font.wrap(hint, Math.min(HINT_WIDTH, root().width() - 2 * HINT_PADDING));
        int lineHeight = font.lineHeight() + LINE_GAP;
        int hintWidth = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * HINT_PADDING;
        int hintHeight = lines.size() * lineHeight - LINE_GAP + 2 * HINT_PADDING;
        int left = Math.max(0, Math.min(x() + HINT_PADDING, root().width() - hintWidth));
        boolean fitsBelow = bottom() + HINT_DISTANCE + hintHeight <= root().height();
        int top = fitsBelow ? bottom() + HINT_DISTANCE : y() - HINT_DISTANCE - hintHeight;
        theme.outlined(
                frame.canvas(), left, top, hintWidth, hintHeight,
                theme.look().controlPointed(), theme.look().background()
        );
        for (int line = 0; line < lines.size(); line++) {
            int lineTop = top + HINT_PADDING + line * lineHeight;
            frame.canvas().label(lines.get(line), left + HINT_PADDING, lineTop, Palette.TEXT);
        }
        return true;
    }

    private boolean isOnControl(double x, double y) {
        return content.children().stream()
                .filter(child -> !(child instanceof Label))
                .anyMatch(child -> child.contains(x, y));
    }

}
