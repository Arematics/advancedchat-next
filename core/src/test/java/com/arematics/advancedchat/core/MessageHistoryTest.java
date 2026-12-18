package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessageHistoryTest {

    private final List<String> events = new ArrayList<>();
    private final MessageHistory history = new MessageHistory(3, 2);

    @BeforeEach
    void recordEvents() {
        history.addListener(new HistoryListener() {

            @Override
            public void onAdded(ChatMessage message) {
                events.add("+" + message.original().plain());
            }

            @Override
            public void onChanged(ChatMessage message) {
                events.add(message.original().plain() + "x" + message.count());
            }

            @Override
            public void onRemoved(ChatMessage message) {
                events.add("-" + message.original().plain());
            }

        });
    }

    @Test
    void stacksEqualMessagesWithinRange() {
        history.add(Messages.server("a"));
        history.add(Messages.server("b"));
        history.add(Messages.server("a"));

        assertEquals(List.of("+a", "+b", "ax2"), events);
        assertEquals(2, history.messages().size());
    }

    @Test
    void doesNotStackOutsideRangeOrWithDifferentStyle() {
        history.add(Messages.server("a"));
        history.add(Messages.server("b"));
        history.add(Messages.server("c"));
        history.add(Messages.server("a"));
        history.add(Messages.server(ChatText.of("a", TextStyle.EMPTY.withColor(0xFF0000)), null));

        assertEquals(List.of("+a", "+b", "+c", "+a", "-a", "+a", "-b"), events);
    }

    @Test
    void serverCanDeleteSignedMessage() {
        Messages.Handle signature = new Messages.Handle("one");
        history.add(Messages.server(ChatText.of("a"), signature));
        history.add(Messages.server(ChatText.of("a"), new Messages.Handle("two")));

        assertTrue(history.removeBySignature(signature));
        assertFalse(history.removeBySignature(signature));
        assertEquals(1, history.messages().size());
    }

    @Test
    void clearEmptiesHistoryAndTellsEveryView() {
        history.add(Messages.server("a"));
        history.add(Messages.server("b"));

        history.clear();

        assertEquals(List.of("+a", "+b", "-b", "-a"), events);
        assertTrue(history.messages().isEmpty());
    }

}
