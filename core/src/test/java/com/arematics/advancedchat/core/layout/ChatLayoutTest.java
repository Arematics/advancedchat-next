package com.arematics.advancedchat.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.InstantSource;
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

class ChatLayoutTest {

    private static final int BAR = 50;
    private static final int PLUS = 38;
    private static final int MENU = 92;
    private static final int LEFT = 5;
    private static final int RIGHT = 60;
    private static final Placement ASIDE = new Placement(1, 1, 150, 80);

    private final MessageHistory history = new MessageHistory(100, 0);
    private final Actions actions = new Actions();
    private Instant now = Instant.EPOCH;
    private ChatLayout chat;

    @BeforeEach
    void setUp() {
        ChatTab trade = new ChatTab("trade", "Trade", TabMatch.CONTAINS, "sell", "/trade ", true, List.of());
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
        assertTrue(open.pictures().isEmpty());

        Recorder closed = record(false);
        assertFalse(closed.fills().contains(border));
    }

    @Test
    void tabsCanBeSwitchedWhileTheChatIsClosed() {
        add("hello", "sell wood");
        now = now.plusSeconds(60);
        assertFalse(record(false).texts().contains("hello"));

        assertEquals("Trade", chat.showNeighbor(1));
        assertTrue(record(false).texts().contains("sell wood"));
        chat.showNeighbor(1);
        assertEquals("all", window(0).active());
        assertEquals("Trade", chat.showNeighbor(-1));
        now = now.plusSeconds(60);
        assertFalse(record(false).texts().contains("sell wood"));
    }

    @Test
    void unreadTabsAreFoundInEveryWindow() {
        assertNull(chat.showNextUnread());

        add("sell wood");
        assertEquals("Trade", chat.showNextUnread());
        assertEquals("trade", window(0).active());
        assertNull(chat.showNextUnread());

        chat.detach("trade");
        assertNull(chat.showNeighbor(1));
    }

    @Test
    void exclusiveTabsTakeTheirMessages() {
        add("hello", "I SELL wood");

        assertTrue(draw(0, 0).containsAll(List.of("hello", "Trade", "1")));
        assertFalse(draw(0, 0).contains("I SELL wood"));

        click(tabX("trade"), BAR);
        assertTrue(draw(0, 0).containsAll(List.of("I SELL wood", "Trade")));
        assertFalse(draw(0, 0).contains("hello"));
    }

    @Test
    void onlyTheFirstExclusiveTabGetsAMessage() {
        chat.add(new ChatTab("wood", "Wood", TabMatch.CONTAINS, "wood", "", true, List.of()));
        click(tabX("all"), BAR);
        add("sell wood");

        assertEquals("Trade", chat.showNextUnread());
        assertNull(chat.showNextUnread());
        assertTrue(draw(0, 0).contains("sell wood"));
        click(tabX("wood"), BAR);
        assertFalse(draw(0, 0).contains("sell wood"));

        chat.setLayout(chat.layout().move("wood", 0, 0));
        assertTrue(draw(0, 0).contains("sell wood"));
        click(tabX("trade"), BAR);
        assertFalse(draw(0, 0).contains("sell wood"));
    }

    @Test
    void knownMessagesAreNotUnreadAfterAServerSwitch() {
        add("sell 1");
        click(tabX("trade"), BAR);
        click(tabX("all"), BAR);
        add("sell 2");

        history.restore(history.messages());

        assertTrue(draw(0, 0).containsAll(List.of("Trade", "1")));
    }

    @Test
    void draggingTheBarMovesTheWindow() {
        chat.press(60, BAR, true);
        chat.drag(62, BAR + 1);
        assertNull(window(0).placement());

        chat.drag(160, 30);
        chat.release(160, 30);

        assertEquals(new Bounds(100, 24, 112, 106), bounds(0));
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

        assertEquals(new Bounds(0, 64, 212, 86), bounds(0));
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
        choose(trade.x() + 2, trade.y() + 2, 0);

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
        choose(tabX("trade"), BAR, 0);
        assertEquals("trade", actions.edited);

        chat.press(PLUS, BAR, true);
        choose(PLUS, BAR, 0);
        assertEquals("new", actions.edited);
        assertEquals(List.of("all", "trade", "new"), window(0).tabs());
    }

    @Test
    void plusOpensAnotherWindow() {
        chat.press(PLUS, BAR, true);
        choose(PLUS, BAR, 1);

        assertEquals(List.of("new"), window(1).tabs());
        assertEquals("new", actions.edited);
        assertFalse(bounds(0).overlaps(bounds(1)));
    }

    @Test
    void menuMovesTabsBetweenWindows() {
        add("hello", "sell 1");
        chat.press(tabX("trade"), BAR, false);
        choose(tabX("trade"), BAR, 2);
        assertEquals(List.of("trade"), window(1).tabs());
        assertTrue(draw(0, 0).containsAll(List.of("hello", "sell 1")));

        Bounds trade = bounds(1);
        chat.press(trade.x() + 4, trade.y() + 4, false);
        assertFalse(draw(0, 0).contains("advancedchat.tab.menu.detach"));
        choose(trade.x() + 4, trade.y() + 4, 2);
        assertEquals(List.of("all", "trade"), window(0).tabs());
        assertEquals(1, chat.layout().windows().size());
    }

    @Test
    void pinnedTabsStayInFront() {
        chat.press(tabX("trade"), BAR, false);
        choose(tabX("trade"), BAR, 1);
        assertEquals(List.of("trade", "all"), window(0).tabs());
        assertEquals("all", window(0).active());

        chat.press(LEFT, BAR, true);
        chat.drag(250, 100);
        chat.release(250, 100);
        assertEquals(1, chat.layout().windows().size());

        chat.press(LEFT, BAR, false);
        List<String> menu = draw(0, 0);
        assertTrue(menu.contains("advancedchat.tab.menu.unpin"));
        assertFalse(menu.contains("advancedchat.tab.menu.detach"));
        chat.press(0, 10, true);

        chat.setLayout(chat.layout().move("all", 0, 0));
        assertEquals(List.of("trade", "all"), window(0).tabs());
        chat.setLayout(chat.layout().detach("all", new Placement(1, 0, 112, 27)));
        assertEquals(2, chat.layout().windows().size());
    }

    @Test
    void tabsLeaveALockedWindow() {
        chat.setLayout(chat.layout().update(0, window(0).withLocked(true)));

        chat.press(tabX("trade"), BAR, true);
        chat.drag(250, 100);
        chat.release(250, 100);
        assertEquals(List.of("trade"), window(1).tabs());
        assertTrue(window(0).locked());
    }

    @Test
    void menuPutsTheWindowBack() {
        chat.setLayout(chat.layout().update(0, window(0).withPlacement(new Placement(0, 0, 112, 27))));
        Bounds moved = bounds(0);
        int menu = moved.right() - 20;
        click(menu, moved.y() + 5);
        choose(menu, moved.y() + 5, 2);
        assertNull(window(0).placement());
    }

    @Test
    void everyTabHasItsOwnTextSize() {
        add("sell 1");
        assertEquals(1, record(true).scales().getFirst());
        Bounds before = bounds(0);

        chat.setLayout(chat.layout().update(chat.layout().tab("trade").withScale(150)));
        assertEquals(1, record(true).scales().getFirst());

        click(tabX("trade"), BAR);
        assertEquals(1.5, record(true).scales().getFirst());
        assertEquals(before, bounds(0));
    }

    @Test
    void menuLocksTheWindow() {
        click(MENU, BAR);
        choose(MENU, BAR, 1);
        assertTrue(window(0).locked());

        click(MENU + 12, BAR);
        assertTrue(draw(0, 0).contains("advancedchat.tab.menu.unlock"));
    }

    @Test
    void windowsOpenedFromTheMenuStayApart() {
        Layout many = chat.layout();
        for (String tab : List.of("a", "b", "c")) many = many.add(LayoutTest.tab(tab), 0);
        chat.setLayout(many);
        draw(0, 0);

        List.of("a", "b", "c").forEach(chat::detach);

        for (int first = 0; first < 4; first++) {
            for (int second = 0; second < first; second++) {
                assertNotEquals(bounds(first), bounds(second));
            }
        }
        assertFalse(bounds(0).overlaps(bounds(1)));
    }

    @Test
    void tabsCollectWhatFiltersFind() {
        add("hello", "a vote");
        chat.setLayout(chat.layout().update(new ChatTab(
                "trade", "Votes", TabMatch.FILTER, "", "", true, List.of("vote", "gone")
        )));
        assertFalse(draw(0, 0).contains("a vote"));

        click(tabX("trade"), BAR);
        assertTrue(draw(0, 0).contains("a vote"));
        assertFalse(draw(0, 0).contains("hello"));

        actions.searched = "hello";
        chat.refreshTabs();
        assertTrue(draw(0, 0).contains("hello"));
        assertFalse(draw(0, 0).contains("a vote"));
    }

    @Test
    void arrowLeadsBackToTheNewestMessage() {
        for (int index = 0; index < 20; index++) add("message " + index);
        assertFalse(draw(0, 0).contains("↓"));

        chat.scroll(3);
        assertTrue(draw(0, 0).contains("↓"));
        add("new");
        assertTrue(draw(0, 0).contains("↓ 1"));
        assertFalse(draw(0, 0).contains("new"));

        click(112 - 10, 150 - 8);
        assertTrue(draw(0, 0).contains("new"));
        assertFalse(draw(0, 0).stream().anyMatch(text -> text.startsWith("↓")));
    }

    @Test
    void heldTabsShowWhereTheyWouldGo() {
        int accent = UiTheme.DEFAULT.accent();
        chat.press(tabX("trade"), BAR, true);
        chat.drag(250, 100);
        assertTrue(record(250, 100).fills().contains(0x50000000 | accent & 0xFFFFFF));
        chat.drag(1, BAR);
        assertFalse(record(1, BAR).fills().contains(0x50000000 | accent & 0xFFFFFF));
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
        ChatTab broken = LayoutTest.tab("a").withMatch(TabMatch.REGEX).withText("([");
        TabFilter filter = new TabFilter(broken, (id, message) -> false);

        assertFalse(filter.isValid());
        assertFalse(filter.test(message("([")));
    }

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

    @Test
    void arrowsLeadToTabsWithoutRoom() {
        addTabs(6);
        assertEquals(List.of("all", "t-1", "t-2"), shownTabs());

        click(LEFT, BAR);
        assertEquals(List.of("all", "t-1", "t-2"), shownTabs());
        click(RIGHT, BAR);
        assertEquals(List.of("t-1", "t-2", "t-3"), shownTabs());
        assertEquals("all", window(0).active());

        chat.scroll(-1);
        assertEquals(List.of("t-1", "t-2", "t-3"), shownTabs());
        draw(30, BAR);
        for (int count = 0; count < 9; count++) chat.scroll(-1);
        assertEquals(List.of("t-4", "t-5", "t-6"), shownTabs());
        draw(30, BAR);
        chat.scroll(1);
        assertEquals(List.of("t-3", "t-4", "t-5"), shownTabs());
    }

    @Test
    void theActiveTabIsVisible() {
        addTabs(6);
        chat.add(new ChatTab("t-7", "t-7", TabMatch.ALL, "", "", false, List.of()));
        assertEquals(List.of("t-5", "t-6", "t-7"), shownTabs());

        click(LEFT, BAR);
        assertEquals(List.of("t-4", "t-5", "t-6"), shownTabs());
        assertEquals("t-7", window(0).active());
    }

    @Test
    void tabsCanBeDroppedBetweenHiddenOnes() {
        addTabs(6);
        click(RIGHT, BAR);
        click(RIGHT, BAR);
        chat.press(15, BAR, true);
        chat.drag(34, BAR);
        chat.release(34, BAR);
        assertEquals(List.of("all", "t-1", "t-3", "t-2", "t-4", "t-5", "t-6"), window(0).tabs());
    }

    @Test
    void arrowsTellAboutUnreadMessages() {
        addTabs(6);
        int accent = UiTheme.DEFAULT.accent();
        long before = record(0, 0).fills().stream().filter(color -> color == accent).count();
        ChatTab last = chat.layout().tab("t-6");
        chat.setLayout(chat.layout().update(new ChatTab("t-6", "t-6", TabMatch.CONTAINS, "x", "", false, List.of())));
        add("x");
        assertFalse(shownTabs().contains(last.name()));
        assertTrue(record(0, 0).fills().stream().filter(color -> color == accent).count() > before);
    }

    private void addTabs(int count) {
        Layout layout = Layout.of(LayoutTest.tab("all"));
        for (int number = 1; number <= count; number++) {
            String name = "t-" + number;
            layout = layout.add(new ChatTab(name, name, TabMatch.CONTAINS, "nothing", "", false, List.of()), 0);
        }
        chat.setLayout(layout.activate("all"));
    }

    private List<String> shownTabs() {
        return draw(0, 0).stream().filter(text -> text.equals("all") || text.startsWith("t-")).toList();
    }

    @Test
    void anotherProfileBeginsInItsMainWindow() {
        chat.setLayout(Layout.of(LayoutTest.tab("main")).add(team(), 0).detach("team", ASIDE).activate("main"));

        assertEquals("", chat.startInput(""));
    }

    @Test
    void deletingATabStaysInItsWindow() {
        chat.setLayout(chat.layout().add(team(), 0).add(LayoutTest.tab("last"), 0).detach("last", ASIDE));
        click(tabX("team"), BAR);
        assertEquals("/tc ", chat.startInput(""));
        chat.setLayout(chat.layout().activate("trade").remove("team"));

        assertEquals("/trade ", chat.startInput(""));
    }

    @Test
    void menuClosesIfTheTabsBelowItChange() {
        chat.press(tabX("trade"), BAR, false);
        assertTrue(draw(0, 0).contains("advancedchat.tab.menu.detach"));
        chat.setLayout(chat.layout().remove("trade"));

        assertFalse(draw(0, 0).contains("advancedchat.tab.menu.detach"));
    }

    @Test
    void heldTabCanDisappear() {
        chat.press(tabX("trade"), BAR, true);
        chat.drag(200, 100);
        Layout without = chat.layout().remove("trade");
        chat.setLayout(without);
        draw(200, 100);
        chat.release(200, 100);

        assertEquals(without, chat.layout());
    }

    @Test
    void nothingIsUnreadThatATabDoesNotShowAnyMore() {
        add("sell wood", "sell stone");
        chat.setLayout(chat.layout().update(chat.layout().tab("trade").withText("stone")));
        assertTrue(draw(0, 0).contains("1"));
        chat.setLayout(chat.layout().update(chat.layout().tab("trade").withText("iron")));

        assertNull(chat.showNextUnread());
    }

    @Test
    void movedWindowIsStoredIfTheChatClosesBeforeItIsReleased() {
        chat.press(RIGHT, BAR, true);
        chat.drag(RIGHT + 30, BAR - 20);
        assertNotNull(window(0).placement());
        record(false);

        assertEquals(chat.layout(), actions.saved);
    }

    private static ChatTab team() {
        return new ChatTab("team", "Team", TabMatch.CONTAINS, "tc", "/tc ", true, List.of());
    }

    private void click(int x, int y) {
        chat.press(x, y, true);
        chat.release(x, y);
    }

    private void choose(int x, int y, int entry) {
        chat.press(x + 1, y + 3 + entry * ChatMenu.ENTRY_HEIGHT + 2, true);
    }

    private int tabX(String tab) {
        return window(0).tabs().indexOf(tab) * 15 + 4;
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
        return WindowView.of(window(index), 100, frame(0, 0)).bounds();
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

    private Recorder record(int pointerX, int pointerY) {
        Recorder canvas = new Recorder();
        chat.draw(canvas, frame(pointerX, pointerY));
        return canvas;
    }

    private ChatFrame frame(int pointerX, int pointerY) {
        return new ChatFrame(400, 200, pointerX, pointerY, 1, new ChatArea(100, 150, 10, 9, 8, 1, 1, true));
    }

    static ChatLayout chat(Layout layout) {
        MessageHistory history = new MessageHistory(10, 0);
        return new ChatLayout(
                history, new FixedWidth(), InstantSource.system(), ChatStyle.DEFAULT, layout, new Actions()
        );
    }

    private static class Actions implements LayoutActions {

        private Layout saved;
        private String edited;
        private String searched = "vote";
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
        public void openSettings() {
        }

        @Override
        public boolean finds(String filter, ChatMessage message) {
            return filter.equals("vote") && message.original().plain().contains(searched);
        }

        @Override
        public String text(String key) {
            return key;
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
