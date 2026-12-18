package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;

/** What the platform adapter reports about the chat. Always called on the main thread. */
public interface ChatFeed {

    void received(@NotNull ChatMessage message);

    void deleted(@NotNull NativeHandle signature);

    /** @param leaving true if the player left the world, false if they cleared the chat on purpose */
    void cleared(boolean leaving);

    /**
     * Called before the chat is cleared only for a moment, for example when a proxy moves the player to another server.
     *
     * @return brings the current messages back
     */
    @NotNull Runnable preserve();

}
