package com.arematics.advancedchat.core.layout;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/**
 * @param name       may be empty, such a tab is named after its messages in the language of the game
 * @param text       searched text or pattern, ignored by a {@link TabMatch} that needs none
 * @param startInput put into the empty input, for example "/msg Alex "
 * @param exclusive  whether its messages disappear from all other tabs; if several want one, the first gets it
 * @param filters    ids of the filters whose messages it shows, only used by {@link TabMatch#FILTER}
 * @param scale      size of its text in percent of the chat scale of the game
 * @param pinned     whether it stays in front of the other tabs and cannot be moved or deleted by accident
 */
public record ChatTab(
        @NotNull String id,
        @NotNull String name,
        @NotNull TabMatch match,
        @NotNull String text,
        @NotNull String startInput,
        boolean exclusive,
        @NotNull List<String> filters,
        int scale,
        boolean pinned
) {

    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;
    private static final int NORMAL_SCALE = 100;

    public ChatTab {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        // From a newer version. A tab that shows too much is better than losing all tabs.
        match = match == null ? TabMatch.ALL : match;
        Objects.requireNonNull(text);
        Objects.requireNonNull(startInput);
        // Missing in files of earlier versions
        filters = filters == null ? List.of() : List.copyOf(filters);
        scale = scale == 0 ? NORMAL_SCALE : Math.clamp(scale, MIN_SCALE, MAX_SCALE);
    }

    public ChatTab(
            @NotNull String id,
            @NotNull String name,
            @NotNull TabMatch match,
            @NotNull String text,
            @NotNull String startInput,
            boolean exclusive,
            @NotNull List<String> filters
    ) {
        this(id, name, match, text, startInput, exclusive, filters, NORMAL_SCALE, false);
    }

    /** A new tab for all messages. */
    public static @NotNull ChatTab create(@NotNull String name) {
        return new ChatTab(UUID.randomUUID().toString(), name, TabMatch.ALL, "", "", false, List.of());
    }

    public @NotNull ChatTab withName(@NotNull String name) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withMatch(@NotNull TabMatch match) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withText(@NotNull String text) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withStartInput(@NotNull String startInput) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withExclusive(boolean exclusive) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withFilters(@NotNull List<String> filters) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withScale(int scale) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    public @NotNull ChatTab withPinned(boolean pinned) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters, scale, pinned);
    }

    /** For tabs of servers, which cannot set what belongs to the player. */
    public @NotNull ChatTab withChoicesOf(@NotNull ChatTab used) {
        return withScale(used.scale).withPinned(used.pinned);
    }

}
