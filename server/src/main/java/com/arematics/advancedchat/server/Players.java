package com.arematics.advancedchat.server;

import java.util.Collection;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/**
 * What has to be known about the players of a server or a proxy.
 *
 * @param <P> a player there
 */
public interface Players<P> {

    @NotNull Collection<? extends P> online();

    @NotNull UUID id(@NotNull P player);

    @NotNull String name(@NotNull P player);

    boolean hasPermission(@NotNull P player, @NotNull String permission);

    /** Sends on the channel of the mod. */
    void send(@NotNull P player, byte @NotNull [] message);

}
