package com.arematics.advancedchat.core.config;

import java.time.Instant;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.CanvasPainter;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.NameHighlighter;
import org.jetbrains.annotations.NotNull;

/** Example messages in a real chat window, so the player sees every change at once. */
class ChatPreview implements CanvasPainter {

    static final int LINES = 4;
    static final int LINE_HEIGHT = 9;

    private static final int MARGIN_LEFT = 4;
    private static final int MARGINS = 12;
    private static final int TEXT_OFFSET = 8;

    /** Nobody has this id, so the head is the default skin Alex. */
    private static final Sender ALEX = new Sender(new UUID(0, 0), "Alex");
    private static final Sender BEN = new Sender(new UUID(0, 1), "Ben");

    private final Settings settings;
    private final TextMeasurer measurer;
    private final Translator translator;
    private final String playerName;
    private final Instant now = Instant.now();
    private ChatWindow window;

    ChatPreview(
            @NotNull Settings settings,
            @NotNull TextMeasurer measurer,
            @NotNull Translator translator,
            @NotNull String playerName
    ) {
        this.playerName = playerName;
        this.settings = settings;
        this.measurer = measurer;
        this.translator = translator;
        refresh();
    }

    void refresh() {
        MessageHistory history = new MessageHistory(LINES, settings.get(ChatSettings.STACK_RANGE));
        window = new ChatWindow(history, measurer, () -> now, ChatStyle.of(settings));

        ChatText restart = ChatText.of(translator.translate("advancedchat.preview.server"), color(0xFFFF55));
        history.add(message(ALEX, translator.translate("advancedchat.preview.player")));
        ChatMessage mention = message(BEN, translator.translate("advancedchat.preview.mention", playerName));
        history.add(settings.get(ChatSettings.HIGHLIGHT_NAME)
                ? NameHighlighter.highlight(mention, playerName, settings.get(ChatSettings.NAME_COLOR))
                : mention);
        history.add(message(restart));
        history.add(message(restart));
    }

    @Override
    public void paint(@NotNull Canvas canvas, int width, int height) {
        ChatArea area = new ChatArea(width - MARGINS, height, LINES, LINE_HEIGHT, TEXT_OFFSET, 1, 0.5f, true);
        canvas.layer(MARGIN_LEFT, 0, 1, false, layer -> window.draw(layer, area));
    }

    private ChatMessage message(Sender sender, String text) {
        ChatText written = ChatText.of(sender.name(), color(0x55FFFF)).append(ChatText.of(": " + text));
        return message(written).withSender(sender);
    }

    private ChatMessage message(ChatText text) {
        return ChatMessage.received(text, MessageSource.SERVER, now, null, null, null);
    }

    private TextStyle color(int rgb) {
        return TextStyle.EMPTY.withColor(rgb);
    }

}
