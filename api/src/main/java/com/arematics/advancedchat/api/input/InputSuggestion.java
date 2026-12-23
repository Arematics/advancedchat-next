package com.arematics.advancedchat.api.input;

import org.jetbrains.annotations.NotNull;

public record InputSuggestion(int start, int end, @NotNull String text, @NotNull String label) {

    public InputSuggestion {
        if (start < 0 || end < start) throw new IllegalArgumentException("Invalid range " + start + " to " + end);
    }

    public InputSuggestion(int start, int end, @NotNull String text) {
        this(start, end, text, text);
    }

}
