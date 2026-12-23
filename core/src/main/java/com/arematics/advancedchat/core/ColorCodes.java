package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The codes {@code &c}, {@code &l}, {@code &r} and {@code &#FFAA00}, as many servers understand them. */
public final class ColorCodes {

    /** Length of {@code &#FFAA00}. */
    public static final int HEX_LENGTH = 8;

    private static final String CODES = "0123456789abcdef";
    private static final int[] COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    private ColorCodes() {
    }

    /** @return the look after this code, or null if there is no such code */
    public static @Nullable TextStyle apply(@NotNull TextStyle before, char letter) {
        char code = Character.toLowerCase(letter);
        int color = CODES.indexOf(code);
        // Like in Minecraft, a color ends the formats before it
        if (color >= 0) return TextStyle.EMPTY.withColor(COLORS[color]);

        boolean bold = before.bold() || code == 'l';
        boolean italic = before.italic() || code == 'o';
        boolean underlined = before.underlined() || code == 'n';
        boolean strikethrough = before.strikethrough() || code == 'm';
        boolean obfuscated = before.obfuscated() || code == 'k';
        return switch (code) {
            case 'k', 'l', 'm', 'n', 'o' ->
                    new TextStyle(before.color(), bold, italic, underlined, strikethrough, obfuscated, null);
            case 'r' -> TextStyle.EMPTY;
            default -> null;
        };
    }

    /** @return the color of a code like {@code &#FFAA00} at this position, or null */
    public static @Nullable TextStyle hex(@NotNull String text, int position) {
        int end = position + HEX_LENGTH;
        if (end > text.length() || text.charAt(position + 1) != '#') return null;

        String hex = text.substring(position + 2, end);
        return hex.matches("[0-9a-fA-F]{6}") ? TextStyle.EMPTY.withColor(Integer.parseInt(hex, 16)) : null;
    }

    /** @return the text in the colors of its codes, without them */
    public static @NotNull ChatText read(@NotNull String text) {
        List<TextSpan> spans = new ArrayList<>();
        TextStyle style = TextStyle.EMPTY;
        int start = 0;
        for (int position = text.indexOf('&'); position >= 0; position = text.indexOf('&', position + 1)) {
            if (position + 1 == text.length()) break;

            TextStyle hex = hex(text, position);
            TextStyle changed = hex == null ? apply(style, text.charAt(position + 1)) : hex;
            if (changed == null) continue;
            if (position > start) spans.add(new TextSpan(text.substring(start, position), style));
            style = changed;
            start = position + (hex == null ? 2 : HEX_LENGTH);
        }
        if (start < text.length()) spans.add(new TextSpan(text.substring(start), style));
        return new ChatText(spans);
    }

    /** @return the text in the colors of its codes, which stay visible; null if there are none */
    public static @Nullable ChatText preview(@NotNull String text) {
        List<TextSpan> spans = new ArrayList<>();
        TextStyle style = TextStyle.EMPTY;
        int start = 0;
        for (int position = text.indexOf('&'); position >= 0; position = text.indexOf('&', position + 1)) {
            if (position + 1 == text.length()) break;

            TextStyle changed = hex(text, position);
            if (changed == null) changed = apply(style, text.charAt(position + 1));
            if (changed == null) continue;
            if (position > start) spans.add(new TextSpan(text.substring(start, position), visible(style)));
            style = changed;
            start = position;
        }
        if (start == 0 && style.equals(TextStyle.EMPTY)) return null;

        spans.add(new TextSpan(text.substring(start), visible(style)));
        return new ChatText(spans);
    }

    /** Wider letters would not fit to the cursor, and unreadable ones cannot be edited. */
    private static TextStyle visible(TextStyle style) {
        return new TextStyle(
                style.color(), false, style.italic(), style.underlined(), style.strikethrough(), false, null
        );
    }

}
