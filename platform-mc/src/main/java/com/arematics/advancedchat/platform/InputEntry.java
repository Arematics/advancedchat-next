package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.input.InputSuggestion;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import org.jetbrains.annotations.NotNull;

public class InputEntry extends Suggestion {

    private final String label;

    InputEntry(@NotNull InputSuggestion suggestion) {
        super(StringRange.between(suggestion.start(), suggestion.end()), suggestion.text());
        this.label = suggestion.label();
    }

    public static @NotNull String labelOf(@NotNull Suggestion suggestion, @NotNull String text) {
        return suggestion instanceof InputEntry entry ? entry.label : text;
    }

}
