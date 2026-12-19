package com.arematics.advancedchat.core.layout;

import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;

/** Menu next to the mouse for one message. Part of the chat and not a screen, so the typed text stays. */
class MessageMenu {

    static final int ENTRY_HEIGHT = 13;

    private static final int PADDING = 5;
    private static final int TEXT_OFFSET = 3;

    /** The input and the hint above it are drawn in front of the chat. */
    private static final int INPUT_HEIGHT = 28;

    private static final int BORDER = 0xFF606068;
    private static final int BACKGROUND = 0xF0202026;
    private static final int POINTED = 0xFF45454F;
    private static final int TEXT = 0xFFFFFFFF;

    private final ChatMessage message;
    private final List<MenuEntry> entries;
    private final int x;
    private final int y;
    private final int width;

    MessageMenu(
            @NotNull ChatMessage message,
            @NotNull List<MenuEntry> entries,
            int x,
            int y,
            @NotNull TextMeasurer measurer
    ) {
        this.message = message;
        this.entries = List.copyOf(entries);
        this.x = x;
        this.y = y;
        this.width = 2 * PADDING + entries.stream()
                .mapToInt(entry -> measurer.width(entry.text(), TextStyle.EMPTY))
                .max().orElse(0);
    }

    boolean belongsTo(@NotNull ChatMessage other) {
        return message.id().equals(other.id());
    }

    void draw(@NotNull Canvas canvas, @NotNull ChatFrame frame) {
        Bounds bounds = bounds(frame);
        canvas.fill(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2, BORDER);
        canvas.fill(bounds.x(), bounds.y(), bounds.width(), bounds.height(), BACKGROUND);
        for (int index = 0; index < entries.size(); index++) {
            Bounds row = new Bounds(bounds.x(), bounds.y() + index * ENTRY_HEIGHT, width, ENTRY_HEIGHT);
            if (row.contains(frame.pointerX(), frame.pointerY())) {
                canvas.fill(row.x(), row.y(), row.width(), row.height(), POINTED);
            }
            canvas.text(ChatText.of(entries.get(index).text()), row.x() + PADDING, row.y() + TEXT_OFFSET, TEXT);
        }
    }

    boolean contains(int pointX, int pointY, @NotNull ChatFrame frame) {
        return bounds(frame).contains(pointX, pointY);
    }

    /** Runs the entry at a point inside of the menu. */
    void choose(int pointY, @NotNull ChatFrame frame) {
        entries.get((pointY - bounds(frame).y()) / ENTRY_HEIGHT).action().run();
    }

    /** Opens below the mouse, or above it if the input is in the way. Never leaves the screen. */
    private Bounds bounds(ChatFrame frame) {
        int height = entries.size() * ENTRY_HEIGHT;
        boolean below = y + height <= frame.screenHeight() - INPUT_HEIGHT;
        return new Bounds(
                Math.max(1, Math.min(x, frame.screenWidth() - width - 1)),
                Math.max(1, below ? y : y - height),
                width, height
        );
    }

}
