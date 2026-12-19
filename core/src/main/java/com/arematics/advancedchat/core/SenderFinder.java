package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.extension.MessageProcessor;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Finds out who wrote a message the server sends as its own, such as "[VIP] Alex [Team]: hello". The name has to stand
 * directly before a separator, only tags may be in between. So "Alex joined the game" is not a message from Alex.
 */
public class SenderFinder implements MessageProcessor {

    /** The name is always near the beginning. Looking further would only find names in the message itself. */
    private static final int SEARCHED_LENGTH = 128;
    private static final String SEPARATORS = ":>»›→➜➤➔⟩❯▶►|┃│";
    private static final String OPENING = "[({<";
    private static final String CLOSING = "])}>";

    /** Players from Bedrock Edition often have a sign in front of their name. */
    private static final Pattern NAME = Pattern.compile("[.*+]?\\w+");

    private final Players players;
    private boolean enabled = true;
    private @Nullable PatternSearch custom;

    public SenderFinder(@NotNull Players players) {
        this.players = players;
    }

    /** @param pattern for unusual servers, its group "name" or first group is the player; empty for none */
    public void configure(boolean enabled, @NotNull String pattern) {
        this.enabled = enabled;
        this.custom = pattern.isEmpty() ? null : new PatternSearch(Pattern.compile(pattern));
    }

    @Override
    public @NotNull ChatMessage process(@NotNull ChatMessage message) {
        if (!enabled || message.sender() != null || message.source() != MessageSource.SERVER) return message;

        String text = message.original().plain();
        Sender sender = findByPattern(text);
        if (sender == null) sender = findByLook(message.original(), text);
        return sender == null ? message : message.withSender(sender);
    }

    private Sender findByPattern(String text) {
        if (custom == null) return null;

        List<MatchResult> matches = custom.findAll(text);
        if (matches.isEmpty()) return null;

        String name = nameIn(matches.getFirst(), text);
        if (name.isBlank()) return null;
        Sender online = players.online(name);
        return online == null ? new Sender(null, name) : online;
    }

    private String nameIn(MatchResult match, String text) {
        int group = match.namedGroups().getOrDefault("name", Math.min(1, match.groupCount()));
        return match.start(group) < 0 ? "" : text.substring(match.start(group), match.end(group)).strip();
    }

    private Sender findByLook(ChatText styled, String text) {
        int end = Math.min(SEARCHED_LENGTH, text.length());
        List<Link> links = null;
        int depth = 0;
        for (int index = 0; index < end; index++) {
            char character = text.charAt(index);
            if (OPENING.indexOf(character) >= 0) depth++;
            if (CLOSING.indexOf(character) >= 0) depth = Math.max(0, depth - 1);
            if (SEPARATORS.indexOf(character) < 0) continue;

            if (links == null) links = links(styled);
            Sender sender = findBefore(index, text, links);
            if (sender != null) return sender;
            // The message starts here, names after it are only mentioned
            if (character == ':' && depth == 0 && !isTime(text, index)) return null;
        }
        return null;
    }

    private static boolean isTime(String text, int colon) {
        return colon > 0 && colon + 1 < text.length()
               && Character.isDigit(text.charAt(colon - 1)) && Character.isDigit(text.charAt(colon + 1));
    }

    private Sender findBefore(int separator, String text, List<Link> links) {
        // A link also works for nicknames and for players on other servers
        for (Link link : links.reversed()) {
            if (link.start >= separator) continue;
            if (onlyTags(text, Math.min(link.end, separator), separator)) return link.sender;
        }

        Sender found = null;
        Matcher names = NAME.matcher(text).region(0, separator);
        while (names.find()) {
            if (!onlyTags(text, names.end(), separator)) continue;

            Sender online = online(names.group());
            if (online != null) found = online;
        }
        return found;
    }

    private Sender online(String name) {
        Sender sender = players.online(name);
        boolean prefixed = !Character.isLetterOrDigit(name.charAt(0)) && name.charAt(0) != '_';
        return sender == null && prefixed ? players.online(name.substring(1)) : sender;
    }

    private List<Link> links(ChatText text) {
        List<Link> links = new ArrayList<>();
        int position = 0;
        for (TextSpan span : text.spans()) {
            int end = position + span.content().length();
            Sender sender = span.style().handle() == null ? null : players.linked(span.style().handle());
            if (sender != null && !span.content().isBlank()) links.add(new Link(position, end, sender));
            position = end;
        }
        return links;
    }

    /** @return whether there are no words except in brackets, and no bracket is still open */
    private static boolean onlyTags(String text, int start, int end) {
        int depth = 0;
        for (int index = start; index < end; index++) {
            char character = text.charAt(index);
            if (OPENING.indexOf(character) >= 0) {
                depth++;
            } else if (CLOSING.indexOf(character) >= 0) {
                // The bracket may also have started before the name, as in "[Alex]"
                depth = Math.max(0, depth - 1);
            } else if (depth == 0 && Character.isLetterOrDigit(character)) {
                return false;
            }
        }
        return depth == 0;
    }

    private record Link(int start, int end, Sender sender) {

    }

}
