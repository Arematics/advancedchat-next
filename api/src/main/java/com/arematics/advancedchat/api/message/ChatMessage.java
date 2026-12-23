package com.arematics.advancedchat.api.message;

import java.time.Instant;
import java.util.UUID;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record ChatMessage(
        @NotNull UUID id,
        @NotNull ChatText original,
        @NotNull ChatText display,
        @NotNull MessageSource source,
        @NotNull Instant receivedAt,
        @Nullable Sender sender,
        @Nullable NativeHandle signature,
        @Nullable NativeHandle indicator,
        @Nullable String channel,
        @Nullable Integer background,
        int count
) {

    public static @NotNull ChatMessage received(
            @NotNull ChatText text,
            @NotNull MessageSource source,
            @NotNull Instant receivedAt,
            @Nullable Sender sender,
            @Nullable NativeHandle signature,
            @Nullable NativeHandle indicator
    ) {
        return new ChatMessage(
                UUID.randomUUID(), text, text, source, receivedAt, sender, signature, indicator, null, null, 1
        );
    }

    public @NotNull ChatMessage withDisplay(@NotNull ChatText display) {
        return copy(display, channel, background, count);
    }

    public @NotNull ChatMessage withChannel(@Nullable String channel) {
        return copy(display, channel, background, count);
    }

    public @NotNull ChatMessage withBackground(@Nullable Integer background) {
        return copy(display, channel, background, count);
    }

    public @NotNull ChatMessage withCount(int count) {
        return copy(display, channel, background, count);
    }

    public @NotNull ChatMessage withSender(@NotNull Sender sender) {
        return new ChatMessage(
                id, original, display, source, receivedAt, sender, signature, indicator, channel, background, count
        );
    }

    public boolean isFromPlayer() {
        return sender != null || source == MessageSource.PLAYER;
    }

    public @NotNull ChatMessage withRepeat(@NotNull ChatMessage repeat) {
        return new ChatMessage(
                id, original, display, source, repeat.receivedAt, sender, signature, indicator, channel, background,
                count + repeat.count
        );
    }

    private ChatMessage copy(ChatText display, String channel, Integer background, int count) {
        return new ChatMessage(
                id, original, display, source, receivedAt, sender, signature, indicator, channel, background, count
        );
    }

}
