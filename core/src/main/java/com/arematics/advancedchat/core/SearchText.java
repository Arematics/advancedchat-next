package com.arematics.advancedchat.core;

import java.util.Arrays;
import java.util.Map;
import java.util.regex.MatchResult;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A message the way filters and tabs see it: the symbols of a resource pack have their names, like
 * {@code :item/gui/friend:}. In the plain text all of them are the same placeholder.
 */
public final class SearchText {

    private final String text;
    /** Place in the plain text for each character, or null if both are the same. */
    private final int @Nullable [] places;

    private SearchText(String text, int @Nullable [] places) {
        this.text = text;
        this.places = places;
    }

    public static @NotNull SearchText of(@NotNull ChatText styled) {
        String plain = styled.plain();
        if (plain.indexOf(Symbols.PLACEHOLDER) < 0) return new SearchText(plain, null);

        StringBuilder text = new StringBuilder();
        int[] places = new int[plain.length()];
        int place = 0;
        for (TextSpan span : styled.spans()) {
            String symbol = span.style().handle() == null ? null : span.style().handle().symbol();
            for (char character : span.content().toCharArray()) {
                int start = text.length();
                if (symbol != null && character == Symbols.PLACEHOLDER) {
                    text.append(':').append(symbol).append(':');
                } else {
                    text.append(character);
                }
                if (text.length() > places.length) places = Arrays.copyOf(places, 2 * text.length());
                Arrays.fill(places, start, text.length(), place++);
            }
        }
        return new SearchText(text.toString(), places);
    }

    public @NotNull String text() {
        return text;
    }

    /** @return the same match with positions in the plain text, always with whole symbols */
    @NotNull MatchResult inPlain(@NotNull MatchResult match) {
        return places == null ? match : new PlainMatch(match);
    }

    private int plainStart(int position) {
        if (position < 0) return position;
        if (position < text.length()) return places[position];
        return text.isEmpty() ? 0 : places[text.length() - 1] + 1;
    }

    private int plainEnd(int start, int end) {
        return end <= start ? plainStart(end) : places[end - 1] + 1;
    }

    private final class PlainMatch implements MatchResult {

        private final MatchResult match;

        private PlainMatch(MatchResult match) {
            this.match = match;
        }

        @Override
        public int start() {
            return start(0);
        }

        @Override
        public int start(int group) {
            return plainStart(match.start(group));
        }

        @Override
        public int end() {
            return end(0);
        }

        @Override
        public int end(int group) {
            return plainEnd(match.start(group), match.end(group));
        }

        @Override
        public String group() {
            return match.group();
        }

        @Override
        public String group(int group) {
            return match.group(group);
        }

        @Override
        public int groupCount() {
            return match.groupCount();
        }

        @Override
        public Map<String, Integer> namedGroups() {
            return match.namedGroups();
        }

    }

}
