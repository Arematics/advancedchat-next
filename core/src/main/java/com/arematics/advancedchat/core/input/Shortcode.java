package com.arematics.advancedchat.core.input;

import java.util.List;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;

/** @param name written as {@code :name:} to get the text */
public record Shortcode(@NotNull String name, @NotNull String text) {

    public static final int MAX_NAME_LENGTH = 32;
    public static final int MAX_TEXT_LENGTH = 200;

    // Has to stand before the defaults, they are checked with it
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]{1," + MAX_NAME_LENGTH + "}");

    /** Only characters the font of the game contains. */
    public static final List<Shortcode> DEFAULTS = List.of(
            new Shortcode("heart", "❤"), new Shortcode("star", "★"), new Shortcode("smile", "☺"),
            new Shortcode("sad", "☹"), new Shortcode("check", "✔"), new Shortcode("cross", "✘"),
            new Shortcode("right", "→"), new Shortcode("left", "←"), new Shortcode("up", "↑"),
            new Shortcode("down", "↓"), new Shortcode("sun", "☀"), new Shortcode("cloud", "☁"),
            new Shortcode("snow", "❄"), new Shortcode("music", "♫"), new Shortcode("skull", "☠"),
            new Shortcode("swords", "⚔"), new Shortcode("pickaxe", "⛏"), new Shortcode("warning", "⚠"),
            new Shortcode("flag", "⚑"), new Shortcode("shrug", "¯\\_(ツ)_/¯"),
            new Shortcode("tableflip", "(╯°□°)╯︵ ┻━┻"), new Shortcode("lenny", "( ͡° ͜ʖ ͡°)")
    );

    public Shortcode {
        if (!isName(name)) throw new IllegalArgumentException("Invalid name: " + name);
        if (text.isBlank() || text.length() > MAX_TEXT_LENGTH) throw new IllegalArgumentException("Invalid text");
    }

    public static boolean isName(@NotNull String name) {
        return NAME.matcher(name).matches();
    }

}
