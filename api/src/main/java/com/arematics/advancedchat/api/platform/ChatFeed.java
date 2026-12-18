package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;

/** What the platform adapter reports about the chat. Always called on the main thread. */
public interface ChatFeed {

    void received(@NotNull ChatMessage message);

    void deleted(@NotNull NativeHandle signature);

    void cleared();

}
