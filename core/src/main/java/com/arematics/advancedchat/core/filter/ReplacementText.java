package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;

/**
 * Writes the new text of a filter. {@code $0} is the found text, {@code $1} to {@code $9} and <code>${name}</code> are its
 * groups. {@code &c}, {@code &l} and {@code &#FFAA00} set color and format, {@code &r} returns to the original look.
 * Everything that is not understood stays as it is written.
 */
class ReplacementText {

    private static final String COLOR_CODES = "0123456789abcdef";
    private static final int[] COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };
    private static final int HEX_LENGTH = 7;

    private final ChatText source;
    private final MatchResult match;
    private final TextStyle original;
    private final List<TextSpan> result = new ArrayList<>();
    private final StringBuilder literal = new StringBuilder();
    private TextStyle codes = TextStyle.EMPTY;

    private ReplacementText(ChatText source, MatchResult match) {
        this.source = source;
        this.match = match;
        this.original = source.slice(match.start(), match.start() + 1).spans().getFirst().style();
    }

    /** New text looks like the beginning of the found text and can be clicked like it. Groups keep their own look. */
    static @NotNull ChatText write(@NotNull String template, @NotNull ChatText source, @NotNull MatchResult match) {
        return new ReplacementText(source, match).write(template);
    }

    private ChatText write(String template) {
        int position = 0;
        while (position < template.length()) {
            int used = switch (template.charAt(position)) {
                case '&' -> readCode(template, position);
                case '$' -> readGroup(template, position);
                default -> 0;
            };
            if (used == 0) {
                literal.append(template.charAt(position));
                used = 1;
            }
            position += used;
        }
        finishLiteral();
        return new ChatText(result);
    }

    /** @return number of characters used, or 0 if this is ordinary text */
    private int readCode(String template, int position) {
        if (position + 1 == template.length()) return 0;

        char code = Character.toLowerCase(template.charAt(position + 1));
        if (code == '&') {
            literal.append('&');
            return 2;
        }
        if (code == '#') return readHex(template, position);

        TextStyle changed = apply(code);
        if (changed == null) return 0;
        setCodes(changed);
        return 2;
    }

    private int readHex(String template, int position) {
        int end = position + 1 + HEX_LENGTH;
        if (end > template.length()) return 0;

        String hex = template.substring(position + 2, end);
        if (!hex.matches("[0-9a-fA-F]{6}")) return 0;
        setCodes(TextStyle.EMPTY.withColor(Integer.parseInt(hex, 16)));
        return 1 + HEX_LENGTH;
    }

    private TextStyle apply(char code) {
        int color = COLOR_CODES.indexOf(code);
        // Like in Minecraft, a color ends the formats before it
        if (color >= 0) return TextStyle.EMPTY.withColor(COLORS[color]);

        boolean bold = codes.bold() || code == 'l';
        boolean italic = codes.italic() || code == 'o';
        boolean underlined = codes.underlined() || code == 'n';
        boolean strikethrough = codes.strikethrough() || code == 'm';
        boolean obfuscated = codes.obfuscated() || code == 'k';
        return switch (code) {
            case 'k', 'l', 'm', 'n', 'o' ->
                    new TextStyle(codes.color(), bold, italic, underlined, strikethrough, obfuscated, null);
            case 'r' -> TextStyle.EMPTY;
            default -> null;
        };
    }

    private void setCodes(TextStyle changed) {
        finishLiteral();
        codes = changed;
    }

    /** @return number of characters used, or 0 if there is no such group */
    private int readGroup(String template, int position) {
        if (position + 1 == template.length()) return 0;

        char next = template.charAt(position + 1);
        if (next >= '0' && next <= '9') return insertGroup(next - '0', 2);
        if (next != '{') return 0;

        int end = template.indexOf('}', position);
        if (end < 0) return 0;
        Integer group = match.namedGroups().get(template.substring(position + 2, end));
        return group == null ? 0 : insertGroup(group, end + 1 - position);
    }

    private int insertGroup(int group, int used) {
        if (group > match.groupCount()) return 0;

        finishLiteral();
        // A group that is not part of this match has no position
        if (match.start(group) >= 0) {
            source.slice(match.start(group), match.end(group)).spans()
                    .forEach(span -> result.add(new TextSpan(span.content(), styled(span.style()))));
        }
        return used;
    }

    private void finishLiteral() {
        if (literal.isEmpty()) return;

        result.add(new TextSpan(literal.toString(), styled(original)));
        literal.setLength(0);
    }

    private TextStyle styled(TextStyle base) {
        if (codes.equals(TextStyle.EMPTY)) return base;
        return new TextStyle(
                codes.color() == null ? base.color() : codes.color(),
                codes.bold(), codes.italic(), codes.underlined(), codes.strikethrough(), codes.obfuscated(),
                base.handle()
        );
    }

}
