package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.text.ChatText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatWindowTest {

    private final MessageHistory history = new MessageHistory(100, 5);
    private Instant now = Instant.EPOCH;
    private final ChatWindow window = new ChatWindow(history, new FixedWidth(), () -> now, ChatStyle.DEFAULT);

    @BeforeEach
    void setUp() {
        history.addListener(window);
    }

    @Test
    void showsNewestLinesInOrder() {
        add("a", "b", "c", "d");

        assertEquals(List.of("b", "c", "d"), shown());
    }

    @Test
    void messagesFadeOutOnlyWhileTheChatIsClosed() {
        add("a");
        now = now.plusMillis(9500);
        assertEquals(64, draw(false).textAlpha().getFirst());

        now = now.plusSeconds(1);
        assertTrue(draw(false).texts().isEmpty());
        assertEquals(List.of("a"), shown());
    }

    @Test
    void scrollingStopsAtBothEnds() {
        add("a", "b", "c", "d");
        shown();

        window.scroll(50);
        assertEquals(List.of("a", "b", "c"), shown());

        window.scroll(-50);
        assertEquals(List.of("b", "c", "d"), shown());
    }

    @Test
    void newMessagesDoNotMoveWhatIsBeingRead() {
        add("a", "b", "c", "d");
        shown();
        window.scroll(1);

        add("e", "f");
        assertEquals(List.of("a", "b", "c", "↓ 2"), shown());

        window.scrollToEnd();
        assertEquals(List.of("d", "e", "f"), shown());
    }

    @Test
    void deletingBelowTheViewDoesNotMoveIt() {
        add("a", "b", "c", "d");
        history.add(Messages.server(ChatText.of("signed"), new Messages.Handle("signature")));
        shown();
        window.scroll(2);

        history.removeBySignature(new Messages.Handle("signature"));

        assertEquals(List.of("a", "b", "c"), shown());
    }

    @Test
    void wrapsAgainWhenTheWidthChanges() {
        add("hello world");
        assertEquals(List.of("hello world"), shown());

        Recorder canvas = new Recorder();
        window.draw(canvas, new ChatArea(8, 100, 3, 9, 8, 1, 1, true));

        assertEquals(List.of("hello ", " world"), canvas.inReadingOrder());
    }

    @Test
    void countsStackedMessages() {
        add("a", "a", "a");

        assertEquals(List.of("a (3)"), shown());
    }

    @Test
    void repeatedMessageBecomesVisibleAgain() {
        add("a");
        now = now.plusSeconds(60);
        history.add(ChatMessage.received(ChatText.of("a"), MessageSource.SERVER, now, null, null, null));

        assertEquals(List.of("a (2)"), draw(false).texts());
    }

    @Test
    void showsOnlyWhatPassesTheFilter() {
        add("a");
        shown();

        window.setFilter(message -> message.source() == MessageSource.PLAYER);
        assertTrue(shown().isEmpty());

        window.setFilter(message -> true);
        assertEquals(List.of("a"), shown());
    }

    @Test
    void usesTheBackgroundOfTheMessage() {
        ChatMessage message = Messages.server("a").withBackground(0x80FF0000);
        history.add(message);

        assertEquals(0x80FF0000, draw(true).fills().getFirst());
    }

    private void add(String... contents) {
        for (String content : contents) {
            history.add(Messages.server(content));
        }
    }

    private List<String> shown() {
        return draw(true).inReadingOrder();
    }

    private Recorder draw(boolean focused) {
        Recorder canvas = new Recorder();
        window.draw(canvas, new ChatArea(20, 100, 3, 9, 8, 1, 0.5f, focused));
        return canvas;
    }

}
