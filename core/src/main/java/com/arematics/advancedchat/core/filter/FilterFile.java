package com.arematics.advancedchat.core.filter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import com.arematics.advancedchat.core.config.JsonFile;
import com.google.gson.Gson;
import org.jetbrains.annotations.NotNull;

/** Stores filters and turns a single one into text that can be shared. */
public class FilterFile {

    private static final String NAME = "filters";
    /** Enough for every useful filter. Shared text comes from anyone, so it must not be endless. */
    private static final int MAX_SHARED_LENGTH = 50_000;

    private static final Gson GSON = new Gson();

    private final JsonFile file;

    public FilterFile(@NotNull Path file) {
        this.file = new JsonFile(file);
    }

    /**
     * @return no filters if there is no file yet
     * @throws IOException if the file cannot be read or is damaged
     */
    public @NotNull List<ChatFilter> read() throws IOException {
        ChatFilter[] stored = file.read(NAME, json -> {
            ChatFilter[] filters = GSON.fromJson(json, ChatFilter[].class);
            Stream.of(filters).forEach(Objects::requireNonNull);
            return filters;
        });
        if (stored == null) return List.of();

        Set<String> ids = new HashSet<>();
        return Stream.of(stored).map(filter -> ids.add(filter.id()) ? filter : filter.copy()).toList();
    }

    public void write(@NotNull List<ChatFilter> filters) throws IOException {
        file.write(NAME, filters);
    }

    static @NotNull String share(@NotNull ChatFilter filter) {
        return GSON.toJson(filter);
    }

    /** @throws IllegalArgumentException if the text is not a shared filter */
    static @NotNull ChatFilter parseShared(@NotNull String text) {
        if (text.length() > MAX_SHARED_LENGTH) throw new IllegalArgumentException("Too long");
        try {
            return Objects.requireNonNull(GSON.fromJson(text, ChatFilter.class)).copy();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Not a filter", exception);
        }
    }

}
