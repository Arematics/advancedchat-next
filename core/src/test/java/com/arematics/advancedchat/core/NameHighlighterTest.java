package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import org.junit.jupiter.api.Test;

class NameHighlighterTest implements Players, Notifier {

    private static final int COLOR = 0xFFAA00;

    private Instant now = Instant.EPOCH;
    private final List<String> sounds = new ArrayList<>();
    private final NameHighlighter highlighter = new NameHighlighter(this, this, () -> now);

    @Test
    void offAtFirst() {
        ChatMessage message = from("Alex", "Hello Steve");

        assertSame(message, highlighter.process(message));
        assertEquals(List.of(), sounds);
    }

    @Test
    void colorsTheNameAndTheLine() {
        highlighter.configure(true, COLOR, false);
        ChatMessage highlighted = highlighter.process(from("Alex", "Hey @steve, where are you, Steve?"));

        assertEquals("Hey @steve, where are you, Steve?", highlighted.display().plain());
        assertEquals(List.of("@steve", "Steve"), colored(highlighted));
        assertNotNull(highlighted.background());
        assertEquals(List.of(), sounds);
    }

    @Test
    void onlyTheWholeName() {
        highlighter.configure(true, COLOR, true);
        for (String text : List.of("Steven", "xSteve", "Steve_2", "nobody")) {
            ChatMessage message = from("Alex", text);
            assertSame(message, highlighter.process(message));
        }
        assertEquals(List.of(), sounds);
    }

    @Test
    void neitherOwnMessagesNorTheServer() {
        highlighter.configure(true, COLOR, true);
        ChatMessage own = from("Steve", "Steve: hello");
        ChatMessage server = Messages.server("Steve joined the game");

        assertSame(own, highlighter.process(own));
        assertSame(server, highlighter.process(server));
        assertEquals(List.of(), sounds);
    }

    @Test
    void soundWithoutColorAndNotTooOften() {
        highlighter.configure(false, COLOR, true);
        ChatMessage message = from("Alex", "Steve!");

        assertSame(message, highlighter.process(message));
        highlighter.process(message);
        assertEquals(1, sounds.size());
        now = now.plusSeconds(2);
        highlighter.process(message);
        assertEquals(2, sounds.size());
    }

    @Test
    void theBackgroundOfAFilterStays() {
        highlighter.configure(true, COLOR, false);
        ChatMessage message = from("Alex", "Steve!").withBackground(5);

        assertEquals(5, highlighter.process(message).background());
    }

    private static ChatMessage from(String sender, String text) {
        return Messages.server(text).withSender(new Sender(null, sender));
    }

    private static List<String> colored(ChatMessage message) {
        ChatText text = message.display();
        return text.spans().stream()
                .filter(span -> span.style().color() != null && span.style().color() == COLOR)
                .map(TextSpan::content)
                .toList();
    }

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
        return List.of();
    }

    @Override
    public Sender linked(NativeHandle handle) {
        return null;
    }

    @Override
    public void playSound(String sound) {
        sounds.add(sound);
    }

    @Override
    public void showToast(ChatText title, ChatText text) {
    }

    @Override
    public void showActionBar(ChatText text) {
    }

    @Override
    public void narrate(String text) {
    }

}
