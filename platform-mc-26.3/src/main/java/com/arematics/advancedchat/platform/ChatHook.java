package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.ChatFeed;
import org.jetbrains.annotations.NotNull;

/** Added to the vanilla chat by a mixin. Methods are prefixed so they cannot clash with those of other mods. */
public interface ChatHook {

    void advancedchat$connect(@NotNull ChatFeed feed, @NotNull TextConverter converter);

    /** Vanilla forgets who wrote a message before it reaches the chat, so it is announced here. */
    void advancedchat$runWithSender(@NotNull Sender sender, @NotNull Runnable task);

}
