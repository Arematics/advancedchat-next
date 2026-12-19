package com.arematics.advancedchat.core.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.core.FakeScreens;
import com.arematics.advancedchat.core.FixedWidth;
import com.arematics.advancedchat.core.MessageHistory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FilterScreensTest {

    private final FakeScreens screens = new FakeScreens();
    private final FakeClient client = new FakeClient();
    private final Filters filters = new Filters(List.of(), () -> "", client, () -> Instant.EPOCH);
    private final MessageHistory history = new MessageHistory(10, 0);
    private final FakeTabs tabs = new FakeTabs();
    private List<ChatFilter> stored = List.of();
    private FilterScreens context;

    @BeforeEach
    void setUp() {
        history.add(ChatMessage.received(
                ChatText.of("hello world"), MessageSource.SERVER, Instant.now(), null, null, null
        ));
        context = new FilterScreens(
                screens, filters, history, (key, arguments) -> key, new FixedWidth(), client, client, tabs,
                name -> null, changed -> stored = changed
        );
        context.open("Global");
    }

    @Test
    void createdFilterIsSavedOnClosing() {
        screens.handler().onClick("new");
        change("text", "world");
        change("replacement", "advancedchat.filter.replacement.found_text");
        change("new_text", "moon");
        change("colored", "true");
        change("color", "#112233");
        screens.close();

        ChatFilter filter = filters.list().getFirst();
        assertEquals(new FilterAction(
                Replacement.FOUND_TEXT, "moon", 0x112233, false, null, Notice.NONE, "", false
        ), filter.action());
        assertEquals("world", filter.condition().text());
        assertEquals(filters.list(), stored);
        assertEquals(1, screens.depth());
    }

    @Test
    void orderStateAndDeleting() {
        create("a");
        create("b");
        String first = filters.list().getFirst().id();

        screens.handler().onClick("down:" + first);
        assertEquals(List.of("b", "a"), names());
        screens.handler().onClick("down:" + first);
        assertEquals(List.of("b", "a"), names());

        change("enabled:" + first, "false");
        assertFalse(filters.list().getLast().enabled());

        screens.handler().onClick("edit:" + first);
        screens.handler().onClick("delete");
        assertEquals(List.of("b"), names());
        assertEquals(List.of("b"), stored.stream().map(ChatFilter::name).toList());
    }

    @Test
    void subFiltersAreStoredWithTheirParent() {
        screens.handler().onClick("new");
        change("name", "parent");
        screens.handler().onClick("children");
        create("child");
        assertEquals("child", stored.getFirst().children().getFirst().name());

        screens.close();
        change("name", "renamed");
        screens.close();
        assertEquals(List.of("renamed"), names());
        assertEquals("child", stored.getFirst().children().getFirst().name());
    }

    @Test
    void sharing() {
        screens.handler().onClick("paste");
        assertTrue(filters.list().isEmpty());

        create("shared");
        screens.handler().onClick("edit:" + filters.list().getFirst().id());
        screens.handler().onClick("share");
        screens.close();
        screens.handler().onClick("paste");
        screens.close();
        assertEquals(List.of("shared", "shared"), names());
    }

    @Test
    void mistakesAndSoundsAreReportedWhileEditing() {
        screens.handler().onClick("new");
        change("match", "advancedchat.filter.match.regex");
        change("text", "([");
        assertEquals("advancedchat.filter.problem.invalid", result());
        change("text", "w.rld");
        assertEquals("advancedchat.filter.result", result());

        change("sound", "advancedchat.filter.sound.block.note_block.bell");
        assertEquals(List.of("block.note_block.bell"), client.sounds);
    }

    @Test
    void filterFromAMessageIsAlwaysKept() {
        context.openNew(context.message("sell now"));
        screens.close();
        assertEquals(List.of("sell now"), names());
        assertEquals(1, client.toasts);
        context.openNew(context.message("unwanted"));
        screens.handler().onClick("delete");
        assertEquals(List.of("sell now"), names());

        context.openNew(context.message("buy now"));
        change("replacement", "advancedchat.filter.replacement.hide");
        screens.close();
        assertEquals("buy now", stored.getLast().condition().text());
        assertNull(filters.process(context.message("Buy now!")));
    }

    @Test
    void filterFromAMessageWithSubFiltersCanBeDeleted() {
        context.openNew(context.message("buy now"));
        screens.handler().onClick("children");
        create("child");
        screens.close();
        assertEquals(1, stored.size());

        screens.handler().onClick("delete");
        assertTrue(stored.isEmpty());
    }

    @Test
    void filterGetsATab() {
        screens.handler().onClick("new");
        change("text", "world");
        screens.handler().onClick("tab");
        assertEquals(List.of(filters.list().getFirst().id()), tabs.filters);
        assertEquals("world", tabs.lastName);
        assertEquals("world", filters.list().getFirst().condition().text());
        assertTrue(filters.finds(tabs.filters.getFirst(), history.messages().getFirst()));

        screens.close();
        screens.handler().onChange("enabled:" + tabs.filters.getFirst(), "false");
        assertFalse(filters.finds(tabs.filters.getFirst(), history.messages().getFirst()));
    }

    private void create(String name) {
        screens.handler().onClick("new");
        change("name", name);
        screens.close();
    }

    private void change(String id, String value) {
        screens.handler().onChange(id, value);
    }

    private String result() {
        return ((UiNode.Label) screens.replaced().get("result_slot")).text().plain();
    }

    private List<String> names() {
        return filters.list().stream().map(ChatFilter::name).toList();
    }

    private static class FakeTabs implements FilterTabs {

        private final List<String> filters = new ArrayList<>();
        private String lastName;

        @Override
        public String tabOf(ChatFilter filter) {
            return filters.contains(filter.id()) ? filter.name() : null;
        }

        @Override
        public void create(ChatFilter filter, String name) {
            filters.add(filter.id());
            lastName = name;
        }

    }

    private static class FakeClient implements ClientActions, Notifier {

        private final List<String> sounds = new ArrayList<>();
        private int toasts;
        private String clipboard = "something else";

        @Override
        public void sendChat(String message) {
        }

        @Override
        public void sendCommand(String command) {
        }

        @Override
        public void copyToClipboard(String text) {
            clipboard = text;
        }

        @Override
        public String clipboard() {
            return clipboard;
        }

        @Override
        public void performClick(NativeHandle handle) {
        }

        @Override
        public void playSound(String sound) {
            sounds.add(sound);
        }

        @Override
        public void showToast(ChatText title, ChatText text) {
            toasts++;
        }

        @Override
        public void showActionBar(ChatText text) {
        }

        @Override
        public void narrate(String text) {
        }

    }

}
