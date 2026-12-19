package com.arematics.advancedchat.paper;

import com.arematics.advancedchat.server.ChatServer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

class ChatService implements AdvancedChatService {

    private final ChatServer<Player> chat;

    ChatService(@NotNull ChatServer<Player> chat) {
        this.chat = chat;
    }

    @Override
    public boolean hasMod(@NotNull Player player) {
        return chat.hasMod(player);
    }

    @Override
    public void setChooser(@Nullable ConfigChooser chooser) {
        chat.setChooser(chooser == null ? null : chooser::choose);
    }

    @Override
    public void refresh(@NotNull Player player) {
        chat.refresh(player);
    }

}
