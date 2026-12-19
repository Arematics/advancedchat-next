package com.arematics.advancedchat.core.layout;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/**
 * @param name       may be empty, such a tab is named after its messages in the language of the game
 * @param text       searched text or pattern, ignored by a {@link TabMatch} that needs none
 * @param startInput put into the empty input, for example "/msg Alex "
 * @param exclusive  whether its messages disappear from all other tabs
 * @param filters    ids of the filters whose messages it shows, only used by {@link TabMatch#FILTER}
 */
public record ChatTab(
        @NotNull String id,
        @NotNull String name,
        @NotNull TabMatch match,
        @NotNull String text,
        @NotNull String startInput,
        boolean exclusive,
        @NotNull List<String> filters
) {

    public ChatTab {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        Objects.requireNonNull(match);
        Objects.requireNonNull(text);
        Objects.requireNonNull(startInput);
        // Missing in files of earlier versions
        filters = filters == null ? List.of() : List.copyOf(filters);
    }

    /** A new tab for all messages. */
    public static @NotNull ChatTab create(@NotNull String name) {
        return new ChatTab(UUID.randomUUID().toString(), name, TabMatch.ALL, "", "", false, List.of());
    }

    public @NotNull ChatTab withName(@NotNull String name) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

    public @NotNull ChatTab withMatch(@NotNull TabMatch match) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

    public @NotNull ChatTab withText(@NotNull String text) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

    public @NotNull ChatTab withStartInput(@NotNull String startInput) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

    public @NotNull ChatTab withExclusive(boolean exclusive) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

    public @NotNull ChatTab withFilters(@NotNull List<String> filters) {
        return new ChatTab(id, name, match, text, startInput, exclusive, filters);
    }

}
