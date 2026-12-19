package com.arematics.advancedchat.paper;

import java.util.Collection;
import java.util.UUID;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.server.Players;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

class PaperPlayers implements Players<Player> {

    private final Plugin plugin;

    PaperPlayers(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull Collection<? extends Player> online() {
        return plugin.getServer().getOnlinePlayers();
    }

    @Override
    public @NotNull UUID id(@NotNull Player player) {
        return player.getUniqueId();
    }

    @Override
    public @NotNull String name(@NotNull Player player) {
        return player.getName();
    }

    @Override
    public boolean hasPermission(@NotNull Player player, @NotNull String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public void send(@NotNull Player player, byte @NotNull [] message) {
        player.sendPluginMessage(plugin, ServerLink.CHANNEL, message);
    }

}
