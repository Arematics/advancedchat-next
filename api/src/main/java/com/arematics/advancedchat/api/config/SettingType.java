package com.arematics.advancedchat.api.config;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/** Kind of a setting. Values are stored and edited as text, so extensions and servers need no classes of their own. */
public sealed interface SettingType<T> {

    /** @throws IllegalArgumentException if the text is not a valid value */
    @NotNull T parse(@NotNull String text);

    default @NotNull String format(@NotNull T value) {
        return value.toString();
    }

    record Toggle() implements SettingType<Boolean> {

        @Override
        public @NotNull Boolean parse(@NotNull String text) {
            return switch (text) {
                case "true" -> true;
                case "false" -> false;
                default -> throw new IllegalArgumentException("Neither true nor false: " + text);
            };
        }

    }

    /** @param step distance between the values offered, for example on a slider */
    record Number(int min, int max, int step) implements SettingType<Integer> {

        @Override
        public @NotNull Integer parse(@NotNull String text) {
            int value = Integer.parseInt(text);
            if (value < min || value > max) throw new IllegalArgumentException("Out of range: " + text);
            return value;
        }

    }

    /** RGB color, written as #RRGGBB. */
    record Color() implements SettingType<Integer> {

        @Override
        public @NotNull Integer parse(@NotNull String text) {
            if (!text.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Not a color: " + text);
            return Integer.parseInt(text.substring(1), 16);
        }

        @Override
        public @NotNull String format(@NotNull Integer value) {
            return String.format("#%06X", value & 0xFFFFFF);
        }

    }

    /** Regular expression, an empty one means none. */
    record Pattern(int maxLength) implements SettingType<String> {

        @Override
        public @NotNull String parse(@NotNull String text) {
            if (text.length() > maxLength) throw new IllegalArgumentException("Too long");
            java.util.regex.Pattern.compile(text);
            return text;
        }

    }

    record Choice(@NotNull List<String> options) implements SettingType<String> {

        public Choice {
            options = List.copyOf(options);
        }

        @Override
        public @NotNull String parse(@NotNull String text) {
            if (!options.contains(text)) throw new IllegalArgumentException("Unknown option: " + text);
            return text;
        }

    }

}
