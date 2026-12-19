package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/**
 * Searches with a pattern the player wrote or got from somebody else. Some patterns need years for a short text and
 * would freeze the game, so every search has a limited effort.
 */
public class PatternSearch {

    /** Counts steps instead of time, so a busy computer never changes the result. Takes a few milliseconds. */
    private static final int MAX_STEPS = 1_000_000;
    private static final int MAX_FAILURES = 3;

    private final Pattern pattern;
    private int failures;

    public PatternSearch(@NotNull Pattern pattern) {
        this.pattern = pattern;
    }

    /** @return all matches that are not empty, or none if the search takes too much effort */
    public @NotNull List<MatchResult> findAll(@NotNull String text) {
        return search(text, Integer.MAX_VALUE);
    }

    /** Also finds symbols by their names. The positions belong to the plain text. */
    public @NotNull List<MatchResult> findAll(@NotNull ChatText text) {
        SearchText searched = SearchText.of(text);
        return findAll(searched.text()).stream().map(searched::inPlain).toList();
    }

    public boolean matches(@NotNull ChatText text) {
        return matches(SearchText.of(text).text());
    }

    public boolean matches(@NotNull String text) {
        return !search(text, 1).isEmpty();
    }

    /** @return true after several failures, such a pattern is not used any more */
    public boolean isTooSlow() {
        return failures >= MAX_FAILURES;
    }

    private List<MatchResult> search(String text, int limit) {
        if (isTooSlow()) return List.of();

        List<MatchResult> matches = new ArrayList<>();
        Matcher matcher = pattern.matcher(new LimitedText(text));
        try {
            while (matches.size() < limit && matcher.find()) {
                if (matcher.start() < matcher.end()) matches.add(matcher.toMatchResult());
            }
            return matches;
        } catch (EffortException | StackOverflowError exception) {
            failures++;
            return List.of();
        }
    }

    private static final class LimitedText implements CharSequence {

        private final String text;
        private int steps;

        private LimitedText(String text) {
            this.text = text;
        }

        @Override
        public int length() {
            return text.length();
        }

        @Override
        public char charAt(int index) {
            if (++steps > MAX_STEPS) throw new EffortException();
            return text.charAt(index);
        }

        @Override
        public @NotNull CharSequence subSequence(int start, int end) {
            return text.substring(start, end);
        }

        @Override
        public @NotNull String toString() {
            return text;
        }

    }

    private static final class EffortException extends RuntimeException {

        private EffortException() {
            super("Pattern takes too much effort", null, false, false);
        }

    }

}
