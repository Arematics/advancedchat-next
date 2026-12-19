package com.arematics.advancedchat.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.FixedWidth;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.Recorder;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The vanilla place is 112 wide and reaches from 60 to 150, so its tab bar starts at 48. Every character is 1 wide. */
class ChatLayoutTest {

    private static final int BAR = 50;

    private final MessageHistory history = new MessageHistory(100, 0);
    private final Actions actions = new Actions();
    private Instant now = Instant.EPOCH;
    private ChatLayout chat;

    @BeforeEach
    void setUp() {
        ChatTab trade = new ChatTab("trade", "Trade", TabMatch.CONTAINS, "sell", "/trade ", true);
        Layout layout = Layout.of(LayoutTest.tab("all")).add(trade, 0).activate("all");
        chat = new ChatLayout(history, new FixedWidth(), () -> now, ChatStyle.DEFAULT, layout, actions);
        history.addListener(chat);
        draw(0, 0);
    }

    @Test
    void themeShowsWhileTheChatIsOpen() {
        Picture logo = new Picture(ByteBuffer.allocate(40)
                .putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(8).putInt(8)
                .array());
        int border = 0xFF123456;
        assertFalse(record(true).fills().contains(border));

        chat.setTheme(new UiTheme(0x28A0FF, 0x101830, border, logo));
        Recorder open = record(true);
        assertTrue(open.fills().containsAll(List.of(border, 0xFF28A0FF)));
        assertEquals(List.of(logo), open.pictures());

        Recorder closed = record(false);
        assertFalse(closed.fills().contains(border));
        assertTrue(closed.pictures().isEmpty());
    }

    @Test
    void exclusiveTabsTakeTheirMessages() {
        add("hello", "I SELL wood");

        assertTrue(draw(0, 0).containsAll(List.of("hello", "Trade 1")));
        assertFalse(draw(0, 0).contains("I SELL wood"));

        click(tabX("trade"), BAR);
        assertTrue(draw(0, 0).containsAll(List.of("I SELL wood", "Trade")));
        assertFalse(draw(0, 0).contains("hello"));
    }

    @Test
    void knownMessagesAreNotUnreadAfterAServerSwitch() {
        add("sell 1");
        click(tabX("trade"), BAR);
        click(tabX("all"), BAR);
        add("sell 2");

        history.restore(history.messages());

        assertTrue(draw(0, 0).contains("Trade 1"));
    }

    @Test
    void draggingTheBarMovesTheWindow() {
        chat.press(60, BAR, true);
        chat.drag(62, BAR + 1);
        assertNull(window(0).placement());

        chat.drag(160, 30);
        chat.release(160, 30);

        assertEquals(new Bounds(100, 28, 112, 102), bounds(0));
        assertEquals(chat.layout(), actions.saved);
    }

    @Test
    void windowsSnapToTheEdge() {
        chat.press(60, BAR, true);
        chat.drag(60 + 285, BAR);
        chat.release(60 + 285, BAR);

        assertEquals(400, bounds(0).right());
    }

    @Test
    void gripChangesTheSizeAndKeepsTheLowerLeftCorner() {
        chat.press(110, BAR, true);
        chat.drag(210, BAR + 20);
        chat.release(210, BAR + 20);

        assertEquals(new Bounds(0, 68, 212, 82), bounds(0));
    }

    @Test
    void lockedWindowsStay() {
        chat.setLayout(chat.layout().update(0, window(0).withLocked(true)));

        chat.press(60, BAR, true);
        assertFalse(chat.drag(160, 30));
        assertNull(window(0).placement());
    }

    @Test
    void tabsCanBePulledOutAndPutBack() {
        chat.press(tabX("trade"), BAR, true);
        chat.drag(250, 100);
        chat.release(250, 100);
        assertEquals(List.of("all"), window(0).tabs());
        assertEquals(List.of("trade"), window(1).tabs());

        Bounds detached = bounds(1);
        draw(0, 0);
        chat.press(detached.x() + 2, detached.y() + 2, true);
        chat.drag(1, BAR);
        chat.release(1, BAR);
        assertEquals(1, chat.layout().windows().size());
        assertEquals(List.of("trade", "all"), window(0).tabs());
    }

    @Test
    void smallWindowsStayReachable() {
        chat.setLayout(chat.layout().detach("trade", new Placement(0, 0.6, 80, 27)));
        Bounds trade = bounds(1);

        click(3, BAR);
        chat.press(trade.x() + 2, trade.y() + 2, false);

        assertTrue(bounds(0).contains(trade.x() + 2, trade.y() + 2));
        assertEquals("trade", actions.edited);
    }

    @Test
    void scrollingMovesTheWindowUnderTheMouse() {
        chat.setLayout(chat.layout().detach("trade", new Placement(1, 0, 112, 27)));
        for (int index = 0; index < 20; index++) {
            add("message " + index, "sell " + index);
        }
        Bounds trade = bounds(1);
        draw(trade.x() + 20, trade.y() + 20);

        chat.scroll(3);

        List<String> shown = draw(0, 0);
        assertTrue(shown.contains("message 19") && shown.contains("sell 16") && !shown.contains("sell 19"));
    }

    @Test
    void clicksOnTextReachTheGame() {
        assertFalse(chat.press(20, 100, true));
        assertFalse(chat.press(300, 100, true));
        assertTrue(chat.press(60, BAR, true));
    }

    @Test
    void rightClickEditsATabAndPlusCreatesOne() {
        chat.press(tabX("trade"), BAR, false);
        assertEquals("trade", actions.edited);

        chat.press(tabX("trade") + 15, BAR, true);
        assertEquals("new", actions.edited);
        assertNotNull(chat.layout().tab("new"));
    }

    @Test
    void startInputFollowsTheTabUntilSomethingIsTyped() {
        assertEquals("", chat.startInput(""));

        click(tabX("trade"), BAR);
        assertEquals("/trade ", chat.startInput(""));
        assertEquals("typed", chat.startInput("typed"));

        click(tabX("all"), BAR);
        assertEquals("", chat.startInput("/trade "));
    }

    @Test
    void hiddenSourcesAppearInNoTab() {
        add("hello");
        chat.showOnly(Set.of(MessageSource.PLAYER));

        assertFalse(draw(0, 0).contains("hello"));
    }

    @Test
    void brokenPatternsStayEmpty() {
        TabFilter filter = new TabFilter(LayoutTest.tab("a").withMatch(TabMatch.REGEX).withText("(["));

        assertFalse(filter.isValid());
        assertFalse(filter.test(message("([")));
    }

    /** The newest line reaches from 141 to 150. */
    @Test
    void rightClickOpensAMenuForTheMessage() {
        add("first", "second");
        assertFalse(chat.press(20, 100, false));

        assertTrue(chat.press(20, 135, false));
        assertEquals("first", actions.menuMessage);
        assertTrue(draw(0, 0).contains("action"));

        click(22, 137);
        assertEquals("first", actions.chosen);
        assertFalse(draw(0, 0).contains("action"));
    }

    @Test
    void menuClosesWithoutAnAction() {
        add("first", "second");
        chat.press(20, 145, false);
        assertTrue(chat.press(90, 100, true));
        assertFalse(draw(0, 0).contains("action"));

        chat.press(20, 145, false);
        chat.press(20, 132, false);
        assertEquals("first", actions.menuMessage);
        history.remove(history.messages().getFirst());
        assertFalse(draw(0, 0).contains("action"));

        chat.press(20, 145, false);
        chat.scroll(1);
        assertFalse(draw(0, 0).contains("action"));
        assertNull(actions.chosen);
    }

    @Test
    void menuStaysOnTheScreen() {
        chat.setLayout(chat.layout().update(0, window(0).withPlacement(new Placement(1, 1, 112, 102))));
        add("first");
        Bounds bounds = bounds(0);
        chat.press(bounds.right() - 1, bounds.bottom() - 1, false);

        click(398, bounds.bottom() - 2);
        assertEquals("first", actions.chosen);
    }

    @Test
    void replyKeepsTypedText() {
        add("first");
        for (String typed : List.of("", "hello", "/home")) {
            chat.press(20, 145, false);
            click(22, 147);
            assertEquals(typed.equals("hello") ? "/msg Alex hello" : "/msg Alex ", chat.startInput(typed));
        }
        assertEquals("typed", chat.startInput("typed"));
    }

    private void click(int x, int y) {
        chat.press(x, y, true);
        chat.release(x, y);
    }

    /** "all" is 11 wide with its padding, then follows a gap of 1. */
    private int tabX(String tab) {
        return window(0).tabs().indexOf(tab) * 12 + 3;
    }

    private void add(String... contents) {
        for (String content : contents) {
            now = now.plusSeconds(1);
            history.add(message(content));
        }
    }

    private ChatMessage message(String content) {
        return ChatMessage.received(ChatText.of(content), MessageSource.SERVER, now, null, null, null);
    }

    private WindowState window(int index) {
        return chat.layout().windows().get(index);
    }

    private Bounds bounds(int index) {
        return WindowView.of(window(index), frame(0, 0)).bounds();
    }

    private List<String> draw(int pointerX, int pointerY) {
        Recorder canvas = new Recorder();
        chat.draw(canvas, frame(pointerX, pointerY));
        return canvas.texts();
    }

    private Recorder record(boolean open) {
        Recorder canvas = new Recorder();
        ChatArea area = new ChatArea(100, 150, 10, 9, 8, 1, 1, open);
        chat.draw(canvas, new ChatFrame(400, 200, 0, 0, 1, area));
        return canvas;
    }

    private ChatFrame frame(int pointerX, int pointerY) {
        return new ChatFrame(400, 200, pointerX, pointerY, 1, new ChatArea(100, 150, 10, 9, 8, 1, 1, true));
    }

    private static class Actions implements LayoutActions {

        private Layout saved;
        private String edited;
        private String menuMessage;
        private String chosen;

        @Override
        public void save(Layout layout) {
            saved = layout;
        }

        @Override
        public void edit(String tab) {
            edited = tab;
        }

        @Override
        public ChatTab createTab() {
            return LayoutTest.tab("new");
        }

        @Override
        public String nameOf(ChatTab tab) {
            return tab.name();
        }

        @Override
        public List<MenuEntry> menuOf(ChatMessage message, Consumer<String> writeCommand) {
            menuMessage = message.original().plain();
            return List.of(new MenuEntry("action", () -> {
                chosen = message.original().plain();
                writeCommand.accept("/msg Alex ");
            }));
        }

    }

}
