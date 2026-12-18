package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/** What the mod may trigger in the running client. Call only on the main thread. */
public interface ClientActions {

    void sendChat(@NotNull String message);

    /** @param command without the leading slash */
    void sendCommand(@NotNull String command);

    void copyToClipboard(@NotNull String text);

    /** Runs a click exactly like the vanilla chat, including its confirmation screens. */
    void performClick(@NotNull NativeHandle handle);

}
