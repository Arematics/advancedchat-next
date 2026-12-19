package com.arematics.advancedchat.core.profile;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * Everything that is stored.
 *
 * @param profiles  the first one is the one everybody has
 * @param servers   by address, an empty one stands for single player
 * @param favorites ids of the profiles that are shown first
 */
public record ProfileData(
        @NotNull List<Profile> profiles,
        @NotNull Map<String, ServerMemory> servers,
        @NotNull Set<String> favorites
) {

    public ProfileData {
        profiles = List.copyOf(profiles);
        servers = Map.copyOf(servers);
        favorites = Set.copyOf(favorites);
        if (profiles.isEmpty() || !profiles.getFirst().isStandard()) {
            throw new IllegalArgumentException("The first profile is missing");
        }
    }

}
