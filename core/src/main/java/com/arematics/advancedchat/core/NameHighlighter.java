package com.arematics.advancedchat.core;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.extension.MessageProcessor;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import org.jetbrains.annotations.NotNull;

/** Points the player at messages in which somebody else writes their name. */
public class NameHighlighter implements MessageProcessor {

    private static final String SOUND = "block.note_block.bell";
    /** Somebody repeating a name must not become an alarm. */
    private static final Duration SOUND_PAUSE = Duration.ofSeconds(1);
    private static final int BACKGROUND_ALPHA = 0x50000000;

    private final Players players;
    private final Notifier notifier;
    private final InstantSource clock;
    private boolean colored;
    private boolean audible;
    private int color;
    private Instant lastSound = Instant.MIN;

    public NameHighlighter(@NotNull Players players, @NotNull Notifier notifier, @NotNull InstantSource clock) {
        this.players = players;
        this.notifier = notifier;
        this.clock = clock;
    }

    public void configure(boolean colored, int color, boolean audible) {
        this.colored = colored;
        this.color = color;
        this.audible = audible;
    }

    @Override
    public @NotNull ChatMessage process(@NotNull ChatMessage message) {
        // The server itself names the player all the time, such as when they join or die
        if (!colored && !audible || message.sender() == null) return message;

        String name = players.ownName();
        if (message.sender().name().equalsIgnoreCase(name)) return message;

        ChatMessage highlighted = highlight(message, name, color);
        if (highlighted == message) return message;

        if (audible) playSound();
        return colored ? highlighted : message;
    }

    /** @return the same message if the name is not in it */
    public static @NotNull ChatMessage highlight(@NotNull ChatMessage message, @NotNull String name, int color) {
        ChatText text = message.display();
        String plain = text.plain();
        Matcher matcher = Pattern.compile(
                "(?<!\\w)@?" + Pattern.quote(name) + "(?!\\w)", Pattern.CASE_INSENSITIVE
        ).matcher(plain);
        List<TextSpan> spans = new ArrayList<>();
        int position = 0;
        while (matcher.find()) {
            spans.addAll(text.slice(position, matcher.start()).spans());
            text.slice(matcher.start(), matcher.end()).spans().forEach(span ->
                    spans.add(new TextSpan(span.content(), span.style().withColor(color))));
            position = matcher.end();
        }
        if (position == 0) return message;

        spans.addAll(text.slice(position, plain.length()).spans());
        ChatMessage colored = message.withDisplay(new ChatText(spans));
        // A filter of the player says more about the message than this
        return message.background() == null ? colored.withBackground(BACKGROUND_ALPHA | color) : colored;
    }

    private void playSound() {
        Instant now = clock.instant();
        if (now.isBefore(lastSound.plus(SOUND_PAUSE))) return;

        lastSound = now;
        notifier.playSound(SOUND);
    }

}
