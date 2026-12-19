package com.arematics.advancedchat.core.filter;

import static java.util.Objects.requireNonNullElse;

import java.util.Locale;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import org.jetbrains.annotations.NotNull;

/**
 * When a filter applies. Values missing in a file become the defaults.
 *
 * @param text   searched text or pattern
 * @param sender name of the player who wrote the message, or empty for everyone
 * @param server part of the server address, or empty for every server
 */
public record FilterCondition(
        @NotNull FilterMatch match,
        @NotNull String text,
        boolean exactCase,
        @NotNull FilterSource source,
        @NotNull String sender,
        @NotNull String server
) {

    public FilterCondition {
        match = requireNonNullElse(match, FilterMatch.CONTAINS);
        text = requireNonNullElse(text, "");
        source = requireNonNullElse(source, FilterSource.ANYONE);
        sender = requireNonNullElse(sender, "");
        server = requireNonNullElse(server, "");
    }

    /** The same search without looking at where a message comes from, for trying it out. */
    @NotNull FilterCondition anywhere() {
        return new FilterCondition(match, text, exactCase, FilterSource.ANYONE, "", "");
    }

    boolean acceptsOrigin(@NotNull ChatMessage message, @NotNull String address) {
        return acceptsSource(message) && acceptsSender(message) && contains(address, server);
    }

    private boolean acceptsSource(ChatMessage message) {
        return switch (source) {
            case ANYONE -> true;
            case PLAYERS -> message.isFromPlayer();
            case SERVER -> message.source() == MessageSource.SERVER && !message.isFromPlayer();
        };
    }

    private boolean acceptsSender(ChatMessage message) {
        if (sender.isBlank()) return true;
        return message.sender() != null && message.sender().name().equalsIgnoreCase(sender.strip());
    }

    private boolean contains(String address, String wanted) {
        return address.toLowerCase(Locale.ROOT).contains(wanted.strip().toLowerCase(Locale.ROOT));
    }

}
