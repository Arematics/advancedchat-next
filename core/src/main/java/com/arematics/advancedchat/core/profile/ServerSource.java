package com.arematics.advancedchat.core.profile;

import java.util.Objects;
import com.arematics.advancedchat.core.server.ServerConfig;
import org.jetbrains.annotations.NotNull;

/**
 * Where a profile comes from if a server has suggested it.
 *
 * @param address  server that updates it
 * @param config   the version the player uses
 * @param seen     newest revision the player was asked about
 * @param showLogo whether the player has agreed to the logo of this version
 */
public record ServerSource(
        @NotNull String address,
        @NotNull ServerConfig config,
        boolean autoUpdate,
        @NotNull String seen,
        boolean showLogo
) {

    public ServerSource {
        Objects.requireNonNull(address);
        Objects.requireNonNull(config);
        Objects.requireNonNull(seen);
    }

    @NotNull ServerSource withAutoUpdate(boolean autoUpdate) {
        return new ServerSource(address, config, autoUpdate, seen, showLogo);
    }

    @NotNull ServerSource withSeen(@NotNull String seen) {
        return new ServerSource(address, config, autoUpdate, seen, showLogo);
    }

    @NotNull ServerSource withLogo(boolean showLogo) {
        return new ServerSource(address, config, autoUpdate, seen, showLogo);
    }

}
