package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/**
 * What the mod may trigger in the running client. Call only on the main thread. Sending and clicking do nothing outside
 * of a world.
 */
public interface ClientActions {

    /** Longer messages are refused by servers. */
    int MAX_CHAT_LENGTH = 256;

    /** @throws IllegalArgumentException if the message is longer than {@link #MAX_CHAT_LENGTH}; nothing is cut silently */
    void sendChat(@NotNull String message);

    /** @param command without the leading slash */
    void sendCommand(@NotNull String command);

    void copyToClipboard(@NotNull String text);

    @NotNull String clipboard();

    /** Runs a click exactly like the vanilla chat, including its confirmation screens. */
    void performClick(@NotNull NativeHandle handle);

}
