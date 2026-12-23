package com.arematics.advancedchat.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.text.ChatText;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class InputAssistantTest {

    private final List<String> failed = new ArrayList<>();
    private boolean enabled = true;
    private final InputAssistant assistant = new InputAssistant(
            new Shortcodes(Shortcode.DEFAULTS), () -> enabled, () -> enabled, (id, exception) -> failed.add(id)
    );

    InputAssistantTest() {
        assistant.register("mentions", () -> enabled, new Mentions(new TwoPlayers()));
        assistant.register("calculator", () -> enabled, new Calculator());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I :he                | I ❤",
            ":HE                  | ❤",
            "a ❤:sta              | a ❤★",
            "hi @al               | hi @Alex",
            "I need 3*64=         | I need 3*64=192",
            "I have 5 3*64=       | I have 5 3*64=192",
            "that is [3 * 64]     | that is 192",
            "[VIP] [1+1]          | [VIP] 2",
            "3*64 =               | 3*64 =192"
    })
    void firstSuggestionOpensItself(String typed, String expected) {
        InputHints hints = assistant.suggest(typed, typed.length());

        assertTrue(hints.automatic());
        assertEquals(expected, apply(typed, hints.suggestions().getFirst()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "hello", "12:30", "minecraft:stone", "::", "me@example", "a@al", "@unknown", "x=", "a=5", "2026=", "5=",
            "max3*4=", "a+3*4=", "[hello]", "]", "=", "[5]", ":nothing_like_this"
    })
    void ordinaryTextIsLeftAlone(String typed) {
        assertEquals(InputHints.NONE.suggestions(), assistant.suggest(typed, typed.length()).suggestions());
    }

    @Test
    void shortStartsWaitForTheTabKey() {
        for (String typed : List.of(":", ":d", "@")) {
            InputHints hints = assistant.suggest(typed, typed.length());
            assertFalse(hints.automatic());
            assertFalse(hints.suggestions().isEmpty());
        }
        assertEquals(Shortcode.DEFAULTS.size(), assistant.suggest(":", 1).suggestions().size());
    }

    @Test
    void onlyTheTextBeforeTheCursorCounts() {
        InputSuggestion suggestion = assistant.suggest("a :hea b", 6).suggestions().getFirst();

        assertEquals("a ❤ b", apply("a :hea b", suggestion));
        assertTrue(suggestion.label().contains(":heart:"));
    }

    @Test
    void beginningsComeBeforeOtherMatches() {
        Shortcodes own = new Shortcodes(List.of(
                new Shortcode("downstar", "1"), new Shortcode("other", "2"), new Shortcode("star", "3")
        ));

        List<String> found = own.suggest(":st", 3).suggestions().stream().map(InputSuggestion::text).toList();
        assertEquals(List.of("3", "1"), found);
    }

    @Test
    void completeShortcodesAreReplacedAtOnce() {
        String typed = "/msg Alex :heart: hi";
        assertEquals("/msg Alex ❤ hi", apply(typed, assistant.complete(typed, 17)));

        assertNull(assistant.complete(typed, typed.length()));
        assertNull(assistant.complete(":unknown:", 9));
        assertNull(assistant.complete("at 12:30:", 9));
        enabled = false;
        assertNull(assistant.complete(typed, 17));
    }

    @Test
    void everythingCanBeTurnedOff() {
        enabled = false;

        for (String typed : List.of(":heart", "@al", "1+1=")) {
            assertTrue(assistant.suggest(typed, typed.length()).suggestions().isEmpty());
        }
        assertNull(assistant.decorate("&atext"));
    }

    @Test
    void failingSourceIsReportedOnce() {
        assistant.register("broken", () -> true, (text, cursor) -> {
            throw new IllegalStateException();
        });
        assistant.suggest("text", 4);
        assistant.suggest("text", 4);

        assertEquals(List.of("broken"), failed);
    }

    @Test
    void colorCodesKeepEveryLetter() {
        String typed = "Hi &aBob &l&#FF0000x&r & y &z";
        ChatText shown = assistant.decorate(typed);

        assertEquals(typed, shown.plain());
        assertNull(shown.spans().getFirst().style().color());
        assertEquals(0x55FF55, shown.slice(4, 5).spans().getFirst().style().color());
        assertFalse(shown.slice(10, 11).spans().getFirst().style().bold());
        assertEquals(0xFF0000, shown.slice(19, 20).spans().getFirst().style().color());
        assertNull(shown.slice(25, 26).spans().getFirst().style().color());
        assertNull(assistant.decorate("Tom & Jerry &"));
    }

    private static String apply(String typed, InputSuggestion suggestion) {
        return typed.substring(0, suggestion.start()) + suggestion.text() + typed.substring(suggestion.end());
    }

    private static class TwoPlayers implements Players {

        @Override
        public String ownName() {
            return "Steve";
        }

        @Override
        public Sender online(String name) {
            return null;
        }

        @Override
        public Collection<String> names() {
            return List.of("Steve", "Alex");
        }

        @Override
        public Sender linked(NativeHandle handle) {
            return null;
        }

    }

}
