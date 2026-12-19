package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;

/** Changes the look of a text. Everything that can be clicked stays clickable. */
final class TextEffects {

    private static final double RAINBOW_LENGTH = 24;

    /** Longer numbers have no Roman form. */
    private static final Pattern NUMBER = Pattern.compile("(?<!\\d)[1-9]\\d{0,3}(?!\\d)");
    private static final int MAX_ROMAN = 3999;
    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_DIGITS = {
            "M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"
    };

    private TextEffects() {
    }

    static @NotNull ChatText colored(@NotNull ChatText text, int color) {
        return new ChatText(text.spans().stream()
                .map(span -> new TextSpan(span.content(), span.style().withColor(color)))
                .toList());
    }

    static @NotNull ChatText rainbow(@NotNull ChatText text) {
        List<TextSpan> letters = new ArrayList<>();
        for (TextSpan span : text.spans()) {
            span.content().codePoints().forEach(letter -> {
                TextStyle style = span.style().withColor(rainbowColor(letters.size()));
                letters.add(new TextSpan(Character.toString(letter), style));
            });
        }
        return new ChatText(letters);
    }

    static @NotNull ChatText backwards(@NotNull ChatText text) {
        ChatText reversed = eachSpan(text, content -> new StringBuilder(content).reverse().toString());
        return new ChatText(reversed.spans().reversed());
    }

    static @NotNull ChatText roman(@NotNull ChatText text) {
        return eachSpan(text, content -> NUMBER.matcher(content)
                .replaceAll(match -> toRoman(Integer.parseInt(match.group()))));
    }

    static @NotNull ChatText owo(@NotNull ChatText text) {
        return eachSpan(text, content -> content.replaceAll("[rl]", "w").replaceAll("[RL]", "W"));
    }

    private static ChatText eachSpan(ChatText text, UnaryOperator<String> change) {
        return new ChatText(text.spans().stream()
                .map(span -> new TextSpan(change.apply(span.content()), span.style()))
                .toList());
    }

    private static int rainbowColor(int position) {
        double angle = 2 * Math.PI * position / RAINBOW_LENGTH;
        return channel(angle) << 16 | channel(angle - 2 * Math.PI / 3) << 8 | channel(angle + 2 * Math.PI / 3);
    }

    /** Never gets dark, so the text stays readable. */
    private static int channel(double angle) {
        return (int) Math.round(170 + 85 * Math.cos(angle));
    }

    private static String toRoman(int number) {
        if (number > MAX_ROMAN) return Integer.toString(number);

        StringBuilder roman = new StringBuilder();
        int rest = number;
        for (int index = 0; index < ROMAN_VALUES.length; index++) {
            while (rest >= ROMAN_VALUES[index]) {
                roman.append(ROMAN_DIGITS[index]);
                rest -= ROMAN_VALUES[index];
            }
        }
        return roman.toString();
    }

}
