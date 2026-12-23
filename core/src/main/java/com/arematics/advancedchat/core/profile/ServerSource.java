package com.arematics.advancedchat.core.profile;

import java.util.Objects;
import com.arematics.advancedchat.core.server.ServerConfig;
import org.jetbrains.annotations.NotNull;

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
