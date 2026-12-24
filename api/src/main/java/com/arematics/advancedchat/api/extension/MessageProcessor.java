package com.arematics.advancedchat.api.extension;

import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Looks at every received message before it is shown, and can change or hide it. Processors run one after another. */
@FunctionalInterface
public interface MessageProcessor {

    /** @return the message to continue with, or null to hide it */
    @Nullable ChatMessage process(@NotNull ChatMessage message);

}
