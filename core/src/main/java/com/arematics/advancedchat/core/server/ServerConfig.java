package com.arematics.advancedchat.core.server;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import org.jetbrains.annotations.NotNull;

/**
 * What a server suggests. It may have several of them and decides which one a player gets.
 *
 * @param id       for example "team"; the decision of the player is kept for each id
 * @param revision changes whenever the content does
 */
public record ServerConfig(
        @NotNull String id,
        @NotNull String revision,
        @NotNull String name,
        @NotNull String description,
        @NotNull ServerTheme theme,
        @NotNull Map<String, String> settings,
        @NotNull List<ChatTab> tabs,
        @NotNull List<ChatFilter> filters
) {

    /** Start of all ids of a server, so they never meet those of the player. */
    public static final String ID_PREFIX = "server:";

    public ServerConfig {
        Stream.of(id, revision, name, description).forEach(Objects::requireNonNull);
        Objects.requireNonNull(theme);
        settings = Map.copyOf(settings);
        tabs = List.copyOf(tabs);
        filters = List.copyOf(filters);
    }

}
