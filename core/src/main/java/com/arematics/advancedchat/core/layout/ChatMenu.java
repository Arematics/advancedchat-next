package com.arematics.advancedchat.core.layout;

import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Menu next to the mouse for a message or a tab. Part of the chat and not a screen, so the typed text stays. */
class ChatMenu {

    static final int ENTRY_HEIGHT = 14;

    private static final int PADDING = 5;
    private static final int TEXT_OFFSET = 3;

    /** The input and the hint above it are drawn in front of the chat. */
    private static final int INPUT_HEIGHT = 28;

    private static final int MARGIN = 3;
    private static final int RADIUS = 4;

    private final @Nullable ChatMessage message;
    private final List<MenuEntry> entries;
    private final int x;
    private final int y;
    private final int width;

    /** @param message the one it is for, or null */
    ChatMenu(
            @Nullable ChatMessage message,
            @NotNull List<MenuEntry> entries,
            int x,
            int y,
            @NotNull TextMeasurer measurer
    ) {
        this.message = message;
        this.entries = List.copyOf(entries);
        this.x = x;
        this.y = y;
        this.width = 2 * (MARGIN + PADDING) + entries.stream()
                .mapToInt(entry -> measurer.width(entry.text(), TextStyle.EMPTY))
                .max().orElse(0);
    }

    boolean belongsTo(@NotNull ChatMessage other) {
        return message != null && message.id().equals(other.id());
    }

    void draw(@NotNull Canvas canvas, @NotNull ChatFrame frame, @NotNull UiTheme theme) {
        Bounds bounds = bounds(frame);
        int border = theme.border() == null ? theme.controlPointed() : theme.border();
        canvas.box(bounds.x(), bounds.y(), bounds.width(), bounds.height(), RADIUS, border);
        canvas.box(
                bounds.x() + 1, bounds.y() + 1, bounds.width() - 2, bounds.height() - 2, RADIUS - 1, theme.card()
        );
        for (int index = 0; index < entries.size(); index++) {
            Bounds row = new Bounds(
                    bounds.x() + MARGIN, bounds.y() + MARGIN + index * ENTRY_HEIGHT, width - 2 * MARGIN, ENTRY_HEIGHT
            );
            if (row.contains(frame.pointerX(), frame.pointerY())) {
                canvas.box(row.x(), row.y(), row.width(), row.height(), RADIUS - 1, theme.controlPointed());
            }
            ChatText text = ChatText.of(entries.get(index).text());
            canvas.text(text, row.x() + PADDING, row.y() + TEXT_OFFSET, Palette.TEXT);
        }
    }

    boolean contains(int pointX, int pointY, @NotNull ChatFrame frame) {
        return bounds(frame).contains(pointX, pointY);
    }

    /** Runs the entry at a point inside of the menu. The margin belongs to the nearest entry. */
    void choose(int pointY, @NotNull ChatFrame frame) {
        int index = (pointY - bounds(frame).y() - MARGIN) / ENTRY_HEIGHT;
        entries.get(Math.clamp(index, 0, entries.size() - 1)).action().run();
    }

    /** Opens below the mouse, or above it if the input is in the way. Never leaves the screen. */
    private Bounds bounds(ChatFrame frame) {
        int height = entries.size() * ENTRY_HEIGHT + 2 * MARGIN;
        boolean below = y + height <= frame.screenHeight() - INPUT_HEIGHT;
        return new Bounds(
                Math.max(1, Math.min(x, frame.screenWidth() - width - 1)),
                Math.max(1, below ? y : y - height),
                width, height
        );
    }

}
