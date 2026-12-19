package com.arematics.advancedchat.core;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.core.config.Settings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Look of a chat window.
 *
 * @param timePattern   pattern of the time in front of a message, or null for none
 * @param timeColor     RGB
 * @param visibleTime   how long messages stay while the chat is closed
 * @param alwaysVisible whether they stay forever instead
 * @param background    RGB, its opacity is a game option
 * @param indicators    whether the trust marker of a message is shown
 * @param heads         whether messages show the head of their player, after the time
 */
public record ChatStyle(
        @Nullable String timePattern,
        int timeColor,
        @NotNull Duration visibleTime,
        boolean alwaysVisible,
        int background,
        boolean indicators,
        boolean heads
) {

    public static final ChatStyle DEFAULT = of(new Settings());

    public static @NotNull ChatStyle of(@NotNull Settings settings) {
        return new ChatStyle(
                settings.get(ChatSettings.TIME_ENABLED) ? settings.get(ChatSettings.TIME_FORMAT) : null,
                settings.get(ChatSettings.TIME_COLOR),
                Duration.ofSeconds(settings.get(ChatSettings.VISIBLE_SECONDS)),
                settings.get(ChatSettings.ALWAYS_VISIBLE),
                settings.get(ChatSettings.BACKGROUND),
                settings.get(ChatSettings.INDICATORS),
                settings.get(ChatSettings.HEADS)
        );
    }

    @NotNull ChatText time(@NotNull Instant instant) {
        if (timePattern == null) return ChatText.EMPTY;

        String time = DateTimeFormatter.ofPattern(timePattern, Locale.ENGLISH)
                .withZone(ZoneId.systemDefault())
                .format(instant);
        return ChatText.of(time + " ", TextStyle.EMPTY.withColor(timeColor));
    }

}
