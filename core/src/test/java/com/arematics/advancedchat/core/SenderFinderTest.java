package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenderFinderTest {

    private final SenderFinder finder = new SenderFinder(new KnownPlayers());

    @ParameterizedTest
    @ValueSource(strings = {
            "Alex: hello",
            "<Alex> hello",
            "[VIP] Alex: hello Steve",
            "[12:30] [VIP] Alex [Team 7] » hello: you",
            "Owner | Alex ➜ hello",
            "» Alex: hello",
            "12:30 Alex: hello",
            "[Alex -> me] hello",
            "(Trade) Steve's friend Alex ★: hello",
            ".Alex: hello",
            "Alex :hello"
    })
    void findsTheWriter(String text) {
        assertEquals("Alex", sender(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            ":",
            "Alex joined the game",
            "Alex was slain by Steve",
            "Alex has made the advancement [Stone Age]",
            "Alex joined the server: welcome",
            "Server: Alex wins",
            "[Alex] hello: no, [Steve]: bye",
            "Nobody: I asked Alex: no",
            "alex: hello",
            "Alexander: hello",
            "Nobody: hello Alex",
            "There are 2 of a max of 8 players online: Alex, Steve",
            "Alex [unfinished: hello"
    })
    void otherTextsHaveNoWriter(String text) {
        assertNull(sender(text));
    }

    @Test
    void namesFarInTheTextDoNotCount() {
        assertNull(sender("x ".repeat(100) + "Alex: hello"));
    }

    @Test
    void linkedNamesWorkForNicknamesAndOtherServers() {
        ChatText text = ChatText.of("[VIP] ").append(linked("Nicky", "Remote")).append(ChatText.of(": hi Alex"));
        ChatMessage result = finder.process(message(text, MessageSource.SERVER));
        assertEquals(new Sender(null, "Remote"), result.sender());
        assertTrue(result.isFromPlayer());

        assertEquals("Remote", sender(linked("Nicky: hello", "Remote")));
        assertNull(sender(linked("Nicky", "Remote").append(ChatText.of(" joined: welcome"))));
        assertNull(sender(ChatText.of("News: ask ").append(linked("Nicky", "Remote"))));
    }

    @Test
    void knownSendersAndOwnMessagesOfTheClientStay() {
        Sender steve = new Sender(UUID.randomUUID(), "Steve");
        ChatMessage signed = message(ChatText.of("Alex: hi"), MessageSource.PLAYER).withSender(steve);
        assertSame(signed, finder.process(signed));

        ChatMessage local = message(ChatText.of("Alex: hi"), MessageSource.CLIENT);
        assertSame(local, finder.process(local));
        assertFalse(local.isFromPlayer());
    }

    @Test
    void ownPatternComesFirst() {
        finder.configure(true, "^#(\\w+)#");
        assertEquals("Unknown", sender("#Unknown# says hi"));
        assertEquals("Alex", sender("Alex: hi"));

        finder.configure(true, "from (?<name>\\w+)|(nobody)");
        assertEquals("Steve", sender("hi from Steve"));
        assertNull(sender("nobody"));

        finder.configure(true, "Steve");
        assertEquals("Steve", sender("Steve waves"));
    }

    @Test
    void canBeTurnedOff() {
        finder.configure(false, "(.+)");

        assertNull(sender("Alex: hello"));
    }

    private String sender(String text) {
        return sender(ChatText.of(text));
    }

    private String sender(ChatText text) {
        Sender sender = finder.process(message(text, MessageSource.SERVER)).sender();
        return sender == null ? null : sender.name();
    }

    private ChatMessage message(ChatText text, MessageSource source) {
        return ChatMessage.received(text, source, Instant.EPOCH, null, null, null);
    }

    private ChatText linked(String text, String player) {
        return ChatText.of(text, new TextStyle(null, false, false, false, false, false, new Messages.Handle(player)));
    }

    private static class KnownPlayers implements Players {

        @Override
        public String ownName() {
            return "Steve";
        }

        @Override
        public List<String> names() {
            return List.of("Alex", "Steve");
        }

        @Override
        public Sender online(String name) {
            return List.of("Alex", "Steve").contains(name) ? new Sender(new UUID(0, 0), name) : null;
        }

        @Override
        public Sender linked(NativeHandle handle) {
            return new Sender(null, ((Messages.Handle) handle).value());
        }

    }

}
