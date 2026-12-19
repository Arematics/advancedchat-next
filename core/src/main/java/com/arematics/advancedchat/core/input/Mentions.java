package com.arematics.advancedchat.core.input;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.extension.SuggestionSource;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import com.arematics.advancedchat.api.platform.Players;
import org.jetbrains.annotations.NotNull;

/** Offers players after "@". Without it the game already completes names with the tab key. */
public class Mentions implements SuggestionSource {

    private static final Pattern STARTED = Pattern.compile("(?<![\\w@.])@(\\w*)$");

    private final Players players;

    public Mentions(@NotNull Players players) {
        this.players = players;
    }

    @Override
    public @NotNull InputHints suggest(@NotNull String text, int cursor) {
        Matcher matcher = STARTED.matcher(text).region(0, cursor).useTransparentBounds(true);
        if (!matcher.find()) return InputHints.NONE;

        String typed = matcher.group(1).toLowerCase(Locale.ROOT);
        List<InputSuggestion> found = players.names().stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .map(name -> new InputSuggestion(matcher.start(), cursor, "@" + name))
                .toList();
        return new InputHints(!typed.isEmpty(), found);
    }

}
