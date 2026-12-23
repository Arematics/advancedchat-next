package com.arematics.advancedchat.core.profile;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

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
