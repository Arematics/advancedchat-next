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

    public static final String ID_PREFIX = "server:";

    public ServerConfig {
        Stream.of(id, revision, name, description).forEach(Objects::requireNonNull);
        Objects.requireNonNull(theme);
        settings = Map.copyOf(settings);
        tabs = List.copyOf(tabs);
        windows = windows == null ? List.of() : List.copyOf(windows);
        filters = List.copyOf(filters);
        examples = examples == null ? List.of() : List.copyOf(examples);
    }

    public @Nullable Placement mainPlacement() {
        return windows.stream().filter(ServerWindow::isMain).map(ServerWindow::placement).findFirst().orElse(null);
    }

    public @Nullable Placement placementOf(@NotNull String tab) {
        return windows.stream()
                .filter(window -> window.tabs().contains(tab))
                .map(ServerWindow::placement)
                .findFirst()
                .orElse(null);
    }

}
