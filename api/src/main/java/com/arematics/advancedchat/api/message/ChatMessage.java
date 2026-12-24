package com.arematics.advancedchat.api.message;

import java.time.Instant;
import java.util.UUID;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One received message. Processors replace it through the {@code with} methods, so id, original text, signature and
 * indicator always survive processing.
 *
 * @param original   text as received, never decorated
 * @param display    text to show, changed by processors
 * @param signature  needed to delete the message when the server asks for it
 * @param indicator  trust marker of the message, such as "not secure"
 * @param channel    channel id such as "trade", or null if unknown
 * @param background ARGB background color, or null for none
 * @param count      how many equal messages this entry stands for
 */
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

    /** Many servers send the messages of players as their own, so the source alone does not tell. */
    public boolean isFromPlayer() {
        return sender != null || source == MessageSource.PLAYER;
    }

    /** Merges an equal message into this one. The newer time counts, so the message becomes visible again. */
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
