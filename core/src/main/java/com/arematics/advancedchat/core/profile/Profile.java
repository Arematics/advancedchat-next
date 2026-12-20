package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.server.ServerConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A complete chat: settings, tabs, windows and filters. Profiles never share anything.
 *
 * @param name     empty for the one everybody has
 * @param settings only what the player has changed
 * @param filters  of the player, those of the server are in its configuration
 * @param server   null if it is not from a server
 */
public record Profile(
        @NotNull String id,
        @NotNull String name,
        @NotNull Map<String, String> settings,
        @NotNull Layout layout,
        @NotNull List<ChatFilter> filters,
        @Nullable ServerSource server
) {

    public static final int MAX_NAME = 40;

    /** The one everybody has. It cannot be deleted. */
    static final String STANDARD = "standard";

    public Profile {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        Objects.requireNonNull(layout);
        settings = Map.copyOf(settings);
        filters = List.copyOf(filters);
    }

    public static @NotNull Profile standard(
            @NotNull Map<String, String> settings,
            @Nullable Layout layout,
            @NotNull List<ChatFilter> filters
    ) {
        return new Profile(STANDARD, "", settings, layout == null ? emptyLayout() : layout, filters, null);
    }

    static @NotNull Profile create(@NotNull String name) {
        return new Profile(newId(), name, Map.of(), emptyLayout(), List.of(), null);
    }

    static @NotNull Profile create(@NotNull ServerSource server) {
        ServerConfig config = server.config();
        Layout layout = ServerTabs.merge(emptyLayout(), null, config, false);
        return new Profile(newId(), config.name(), Map.of(), layout, List.of(), server);
    }

    /**
     * What a server has set becomes part of the copy. It does not belong to the server any more, otherwise two profiles
     * would wait for the same updates.
     */
    @NotNull Profile copy(@NotNull String name) {
        Map<String, String> allSettings = new HashMap<>();
        List<ChatFilter> allFilters = new ArrayList<>();
        if (server != null) {
            allSettings.putAll(server.config().settings());
            allFilters.addAll(server.config().filters());
        }
        allSettings.putAll(settings);
        allFilters.addAll(filters);
        return new Profile(newId(), name, allSettings, layout, allFilters, null);
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }

    private static Layout emptyLayout() {
        return Layout.of(ChatTab.create(""));
    }

    /** @return as it was in the beginning, or as the server wants it */
    @NotNull Profile reset() {
        Profile fresh = server == null ? create(name) : create(server);
        return new Profile(id, name, Map.of(), fresh.layout, List.of(), server);
    }

    @NotNull Profile withName(@NotNull String name) {
        return new Profile(id, name, settings, layout, filters, server);
    }

    @NotNull Profile withSettings(@NotNull Map<String, String> settings) {
        return new Profile(id, name, settings, layout, filters, server);
    }

    @NotNull Profile withLayout(@NotNull Layout layout) {
        return new Profile(id, name, settings, layout, filters, server);
    }

    @NotNull Profile withFilters(@NotNull List<ChatFilter> filters) {
        return new Profile(id, name, settings, layout, filters, server);
    }

    @NotNull Profile withServer(@NotNull ServerSource server) {
        return new Profile(id, name, settings, layout, filters, server);
    }

    public boolean isStandard() {
        return id.equals(STANDARD);
    }

    public @NotNull UiTheme look() {
        return server == null ? UiTheme.DEFAULT : server.config().theme().toUi(server.showLogo());
    }

    /** @return whether an update would overwrite something the player did */
    boolean isChanged() {
        if (server == null) return false;

        ServerConfig config = server.config();
        if (settings.keySet().stream().anyMatch(config.settings()::containsKey)) return true;
        return config.tabs().stream().anyMatch(tab -> {
            ChatTab used = layout.tab(tab.id());
            return used == null || !tab.withChoicesOf(used).equals(used);
        });
    }

}
