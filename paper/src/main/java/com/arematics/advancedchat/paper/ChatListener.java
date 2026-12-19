package com.arematics.advancedchat.paper;

import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.server.ChatServer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.jetbrains.annotations.NotNull;

class ChatListener implements Listener {

    private final ChatServer<Player> chat;

    ChatListener(@NotNull ChatServer<Player> chat) {
        this.chat = chat;
    }

    /** The mod tells which channels it knows when the player joins. */
    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(ServerLink.CHANNEL)) chat.connect(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        chat.disconnect(event.getPlayer());
    }

}
