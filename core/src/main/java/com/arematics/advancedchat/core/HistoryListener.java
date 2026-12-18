package com.arematics.advancedchat.core;

import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;

public interface HistoryListener {

    void onAdded(@NotNull ChatMessage message);

    /** The message has the same id as the one it replaces. */
    void onChanged(@NotNull ChatMessage message);

    void onRemoved(@NotNull ChatMessage message);

}
