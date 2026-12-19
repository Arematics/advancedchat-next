package com.arematics.advancedchat.velocity;

import java.util.Collection;
import java.util.UUID;
import com.arematics.advancedchat.server.Players;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import org.jetbrains.annotations.NotNull;

class ProxyPlayers implements Players<Player> {

    private final ProxyServer proxy;
    private final ChannelIdentifier channel;

    ProxyPlayers(@NotNull ProxyServer proxy, @NotNull ChannelIdentifier channel) {
        this.proxy = proxy;
        this.channel = channel;
    }

    @Override
    public @NotNull Collection<? extends Player> online() {
        return proxy.getAllPlayers();
    }

    @Override
    public @NotNull UUID id(@NotNull Player player) {
        return player.getUniqueId();
    }

    @Override
    public @NotNull String name(@NotNull Player player) {
        return player.getUsername();
    }

    @Override
    public boolean hasPermission(@NotNull Player player, @NotNull String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public void send(@NotNull Player player, byte @NotNull [] message) {
        player.sendPluginMessage(channel, message);
    }

}
