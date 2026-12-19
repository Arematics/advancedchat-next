package com.arematics.advancedchat.core.server;

import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @param current  id of the configuration the server has offered last, used until it says something else
 * @param profiles by id of the configuration
 */
public record KnownServer(@Nullable String current, @NotNull Map<String, ServerProfile> profiles) {

    public KnownServer {
        profiles = Map.copyOf(profiles);
    }

    @Nullable ServerProfile profile(@Nullable String id) {
        return id == null ? null : profiles.get(id);
    }

    @NotNull KnownServer withCurrent(@Nullable String current) {
        return new KnownServer(current, profiles);
    }

    @NotNull KnownServer with(@NotNull ServerProfile profile) {
        Map<String, ServerProfile> changed = new HashMap<>(profiles);
        changed.put(profile.config().id(), profile);
        return new KnownServer(current, changed);
    }

}
