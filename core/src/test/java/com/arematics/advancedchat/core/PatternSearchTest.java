package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class PatternSearchTest {

    @Test
    void findsEverythingExceptEmptyMatches() {
        PatternSearch search = new PatternSearch(Pattern.compile("a*"));

        assertEquals(List.of("aa", "a"), search.findAll("aab a").stream().map(MatchResult::group).toList());
    }

    @Test
    void endlessPatternIsStoppedAndFinallyGivenUp() {
        PatternSearch search = new PatternSearch(Pattern.compile("(.*)(.*)(.*)(.*)(.*)x"));
        String text = "a".repeat(200);

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertFalse(search.matches(text));
            assertFalse(search.isTooSlow());
            assertFalse(search.matches(text));
            assertFalse(search.matches(text));
        });
        assertTrue(search.isTooSlow());
        assertFalse(search.matches("x"));
    }

    @Test
    void veryDeepPatternDoesNotCrash() {
        PatternSearch search = new PatternSearch(Pattern.compile("(a|b)*c"));

        assertFalse(search.matches("ab".repeat(100_000)));
    }

}
