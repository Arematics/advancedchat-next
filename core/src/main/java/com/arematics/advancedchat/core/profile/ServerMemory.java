package com.arematics.advancedchat.core.profile;

import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What is remembered about a server.
 *
 * @param offered  id of the configuration the server had for the player last, or null
 * @param chosen   id of the profile the player wants there, or null for the one of the server
 * @param declined ids of configurations the player does not want to be asked about
 */
public record ServerMemory(@Nullable String offered, @Nullable String chosen, @NotNull Set<String> declined) {

    static final ServerMemory EMPTY = new ServerMemory(null, null, Set.of());

    public ServerMemory {
        declined = declined == null ? Set.of() : Set.copyOf(declined);
    }

    @NotNull ServerMemory withOffered(@Nullable String offered) {
        return new ServerMemory(offered, chosen, declined);
    }

    @NotNull ServerMemory withChosen(@Nullable String chosen) {
        return new ServerMemory(offered, chosen, declined);
    }

    @NotNull ServerMemory withDeclined(@NotNull String id, boolean isDeclined) {
        Set<String> changed = new HashSet<>(declined);
        if (isDeclined) changed.add(id);
        if (!isDeclined) changed.remove(id);
        return new ServerMemory(offered, chosen, changed);
    }

}
