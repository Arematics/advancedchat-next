package com.arematics.advancedchat.core.server;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Placement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a server suggests. It may have several of them and decides which one a player gets.
 *
 * @param id       for example "team"; the decision of the player is kept for each id
 * @param revision changes whenever the content does
 * @param examples messages for the preview, or empty to make some up
 * @param windows  for some of the tabs, all others belong to the first window of the player
 */
public record ServerConfig(
        @NotNull String id,
        @NotNull String revision,
        @NotNull String name,
        @NotNull String description,
        @NotNull ServerTheme theme,
        @NotNull Map<String, String> settings,
        @NotNull List<ChatTab> tabs,
        @NotNull List<ServerWindow> windows,
        @NotNull List<ChatFilter> filters,
        @NotNull List<String> examples
) {

    /** Start of all ids of a server, so they never meet those of the player. */
    public static final String ID_PREFIX = "server:";

    public ServerConfig {
        Stream.of(id, revision, name, description).forEach(Objects::requireNonNull);
        Objects.requireNonNull(theme);
        settings = Map.copyOf(settings);
        tabs = List.copyOf(tabs);
        // Missing in files of earlier versions
        windows = windows == null ? List.of() : List.copyOf(windows);
        filters = List.copyOf(filters);
        examples = examples == null ? List.of() : List.copyOf(examples);
    }

    /** @return where the server wants the first window of the player, or null */
    public @Nullable Placement mainPlacement() {
        return windows.stream().filter(ServerWindow::isMain).map(ServerWindow::placement).findFirst().orElse(null);
    }

    /** @return where the server wants a tab, or null for the first window of the player */
    public @Nullable Placement placementOf(@NotNull String tab) {
        return windows.stream()
                .filter(window -> window.tabs().contains(tab))
                .map(ServerWindow::placement)
                .findFirst()
                .orElse(null);
    }

}
