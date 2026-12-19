package com.arematics.advancedchat.core.ui;

import java.time.Instant;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.CanvasPainter;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.MessageHistory;
import org.jetbrains.annotations.NotNull;

/** Shows messages in a screen exactly as the chat would. */
public class MessagePreview implements CanvasPainter {

    private static final int LINE_HEIGHT = 9;
    private static final int TEXT_OFFSET = 8;
    private static final int INDENT = 4;
    private static final int MARGINS = 12;
    private static final float BACKGROUND_OPACITY = 0.5f;

    private final TextMeasurer measurer;
    private final int lines;
    private ChatWindow window;

    public MessagePreview(@NotNull TextMeasurer measurer, int lines) {
        this.measurer = measurer;
        this.lines = lines;
        show(List.of());
    }

    /** @param messages oldest first, only the newest ones have room */
    public final void show(@NotNull List<ChatMessage> messages) {
        MessageHistory newest = new MessageHistory(lines, 0);
        newest.restore(messages.subList(Math.max(0, messages.size() - lines), messages.size()));
        window = new ChatWindow(newest, measurer, Instant::now, ChatStyle.DEFAULT);
    }

    public @NotNull UiNode node() {
        return new UiNode.Drawing(lines * LINE_HEIGHT, this);
    }

    @Override
    public void paint(@NotNull Canvas canvas, int width, int height) {
        ChatArea area = new ChatArea(
                width - MARGINS, height, lines, LINE_HEIGHT, TEXT_OFFSET, 1, BACKGROUND_OPACITY, true
        );
        canvas.layer(INDENT, 0, 1, false, layer -> window.draw(layer, area));
    }

}
