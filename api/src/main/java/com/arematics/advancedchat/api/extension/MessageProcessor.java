package com.arematics.advancedchat.api.extension;

import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface MessageProcessor {

    /** @return the message to continue with, or null to hide it */
    @Nullable ChatMessage process(@NotNull ChatMessage message);

}
