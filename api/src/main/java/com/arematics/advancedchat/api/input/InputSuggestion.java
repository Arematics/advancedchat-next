package com.arematics.advancedchat.api.input;

import org.jetbrains.annotations.NotNull;

/**
 * Replaces a part of the typed text.
 *
 * @param start first replaced position, the same as {@code end} to only insert
 * @param text  new text
 * @param label shown in the list instead of the text
 */
public record InputSuggestion(int start, int end, @NotNull String text, @NotNull String label) {

    public InputSuggestion {
        if (start < 0 || end < start) throw new IllegalArgumentException("Invalid range " + start + " to " + end);
    }

    public InputSuggestion(int start, int end, @NotNull String text) {
        this(start, end, text, text);
    }

}
