package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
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
    void messagesCanStayForever() {
        Settings settings = new Settings();
        settings.choose(ChatSettings.ALWAYS_VISIBLE, "true");
        window.setStyle(ChatStyle.of(settings));
        add("a");
        now = now.plusSeconds(3600);

        assertEquals(List.of("a"), draw(false).texts());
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
        assertEquals(List.of("a", "b", "c"), shown());
        assertEquals(2, window.unread());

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
    void deletedMessagesAreNotUnread() {
        for (int number = 0; number < 30; number++) add("line " + number);
        draw(true);
        window.scroll(5);
        add("one", "two");
        assertEquals(2, window.unread());
        history.remove(history.messages().getLast());
        assertEquals(1, window.unread());
        history.remove(history.messages().getFirst());

        assertEquals(1, window.unread());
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

    /** The window is 20 wide, a head takes 10 of it. */
    @Test
    void headStandsInFrontOfTheFirstLineOnly() {
        UUID alex = new UUID(0, 1);
        showHeads(new Settings());
        history.add(Messages.server("hello wide world").withSender(new Sender(alex, "Alex")));

        Recorder canvas = draw(true);
        assertEquals(2, canvas.texts().size());
        assertEquals(List.of(10, 10), canvas.textLeft());
        assertEquals(List.of(alex), canvas.heads());
    }

    /** The time takes 6 of 20, so "hello" does not fit next to it any more and wraps. */
    @Test
    void headStandsBehindTheTime() {
        Settings settings = new Settings();
        settings.set(Layer.USER, ChatSettings.TIME_ENABLED, "true");
        showHeads(settings);
        history.add(Messages.server("a hello").withSender(new Sender(new UUID(0, 1), "Alex")));

        Recorder canvas = draw(true);
        assertEquals(List.of(6), canvas.headLeft());
        assertEquals(List.of(0, 0, 16), canvas.textLeft());
        assertEquals(" hello", canvas.texts().getFirst());
        assertTrue(canvas.texts().get(1).matches("\\d\\d:\\d\\d "));
        assertEquals("a ", canvas.texts().getLast());
    }

    @Test
    void timeStandsInFrontOfASingleLineBetweenEmptyOnes() {
        showTime();
        add("\n \n shop\n");

        List<String> texts = draw(true).texts().stream().filter(text -> !text.isBlank()).toList();
        assertEquals(1, texts.size());
        assertTrue(texts.getFirst().matches("\\d\\d:\\d\\d  shop"));
    }

    @Test
    void timeStandsAboveSeveralLines() {
        showTime();
        add("\none\ntwo");

        List<String> texts = draw(true).inReadingOrder();
        assertTrue(texts.getFirst().matches("\\d\\d:\\d\\d "));
        assertEquals(List.of("one", "two"), texts.subList(1, 3));
    }

    @Test
    void headStandsInTheLineWithTheText() {
        showHeads(new Settings());
        history.add(Messages.server("\n\na").withSender(new Sender(new UUID(0, 1), "Alex")));

        Recorder canvas = draw(true);
        assertEquals(1, canvas.heads().size());
        assertEquals("a", canvas.texts().getFirst());
    }

    private void showTime() {
        Settings settings = new Settings();
        settings.set(Layer.USER, ChatSettings.TIME_ENABLED, "true");
        window.setStyle(ChatStyle.of(settings));
    }

    @Test
    void noHeadWithoutAKnownPlayer() {
        showHeads(new Settings());
        add("a");
        history.add(Messages.server("b").withSender(new Sender(null, "Remote")));

        Recorder canvas = draw(true);
        assertEquals(List.of(0, 0), canvas.textLeft());
        assertTrue(canvas.heads().isEmpty());
    }

    @Test
    void headsAreOffAtFirst() {
        history.add(Messages.server("a").withSender(new Sender(new UUID(0, 1), "Alex")));

        Recorder canvas = draw(true);
        assertTrue(canvas.heads().isEmpty());
        assertEquals(List.of(0), canvas.textLeft());

        showHeads(new Settings());
        assertEquals(1, draw(true).heads().size());
    }

    private void showHeads(Settings settings) {
        settings.set(Layer.USER, ChatSettings.HEADS, "true");
        window.setStyle(ChatStyle.of(settings));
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
