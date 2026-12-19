package com.arematics.advancedchat.core.server;

import java.util.Map;
import java.util.Objects;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.layout.Layout;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What the player has decided about one configuration of a server.
 *
 * @param config     the version that is used, or the one that was declined
 * @param seen       revision the player was last asked about
 * @param changes    settings the player has changed since
 * @param layout     tabs and windows on this server, or null if the server has no tabs
 * @param showLogo   whether the player has agreed to the logo of this version
 */
public record ServerProfile(
        @NotNull ServerConfig config,
        boolean accepted,
        boolean autoUpdate,
        @NotNull String seen,
        @NotNull Map<String, String> changes,
        @Nullable Layout layout,
        boolean showLogo
) {

    public ServerProfile {
        Objects.requireNonNull(config);
        Objects.requireNonNull(seen);
        changes = Map.copyOf(changes);
    }

    static @NotNull ServerProfile declined(@NotNull ServerConfig config) {
        return new ServerProfile(config, false, false, config.revision(), Map.of(), null, false);
    }

    @NotNull ServerProfile withAutoUpdate(boolean autoUpdate) {
        return new ServerProfile(config, accepted, autoUpdate, seen, changes, layout, showLogo);
    }

    @NotNull ServerProfile withSeen(@NotNull String seen) {
        return new ServerProfile(config, accepted, autoUpdate, seen, changes, layout, showLogo);
    }

    @NotNull ServerProfile withChanges(@NotNull Map<String, String> changes) {
        return new ServerProfile(config, accepted, autoUpdate, seen, changes, layout, showLogo);
    }

    @NotNull ServerProfile withLayout(@Nullable Layout layout) {
        return new ServerProfile(config, accepted, autoUpdate, seen, changes, layout, showLogo);
    }

    @NotNull ServerProfile withLogo(boolean showLogo) {
        return new ServerProfile(config, accepted, autoUpdate, seen, changes, layout, showLogo);
    }

    public @NotNull UiTheme look() {
        return config.theme().toUi(showLogo);
    }

    /** @return the logo the player has agreed to, or null */
    @Nullable String allowedLogo() {
        return accepted && showLogo ? config.theme().logo() : null;
    }

    /** @return whether an update would overwrite something the player did */
    boolean isChanged() {
        if (!changes.isEmpty()) return true;
        return layout != null && config.tabs().stream().anyMatch(tab -> !tab.equals(layout.tab(tab.id())));
    }

}
