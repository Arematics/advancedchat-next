package com.arematics.advancedchat.core.input;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import com.arematics.advancedchat.api.extension.SuggestionSource;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Turns {@code :heart:} into a symbol and offers the matching ones while typing. A single colon and tab lists all. */
public class Shortcodes implements SuggestionSource {

    /** Shorter ones are mostly smileys such as ":D". */
    private static final int AUTOMATIC_LENGTH = 2;

    /** After letters and digits a colon belongs to a time or an item such as "minecraft:stone". */
    private static final String BEGINNING = "(?<![\\p{L}\\p{N}:]):";
    private static final Pattern STARTED = Pattern.compile(BEGINNING + "(\\w*)$");
    private static final Pattern COMPLETE = Pattern.compile(BEGINNING + "(\\w+):$");

    private List<Shortcode> all;

    public Shortcodes(@NotNull List<Shortcode> all) {
        this.all = List.copyOf(all);
    }

    public @NotNull List<Shortcode> list() {
        return all;
    }

    public void set(@NotNull List<Shortcode> changed) {
        all = List.copyOf(changed);
    }

    @Override
    public @NotNull InputHints suggest(@NotNull String text, int cursor) {
        Matcher matcher = STARTED.matcher(text).region(0, cursor).useTransparentBounds(true);
        if (!matcher.find()) return InputHints.NONE;

        String typed = matcher.group(1).toLowerCase(Locale.ROOT);
        Stream<Shortcode> beginning = all.stream().filter(code -> code.name().startsWith(typed));
        Stream<Shortcode> containing = all.stream()
                .filter(code -> code.name().contains(typed) && !code.name().startsWith(typed));
        return new InputHints(typed.length() >= AUTOMATIC_LENGTH, Stream.concat(beginning, containing)
                .map(code -> new InputSuggestion(
                        matcher.start(), cursor, code.text(), code.text() + "  :" + code.name() + ":"
                ))
                .toList());
    }

    @Nullable InputSuggestion complete(@NotNull String text, int cursor) {
        Matcher matcher = COMPLETE.matcher(text).region(0, cursor);
        if (!matcher.find()) return null;

        String name = matcher.group(1).toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(code -> code.name().equals(name))
                .map(code -> new InputSuggestion(matcher.start(), cursor, code.text()))
                .findFirst().orElse(null);
    }

}
