package com.arematics.advancedchat.api.input;

import java.util.List;
import org.jetbrains.annotations.NotNull;

public record InputHints(boolean automatic, @NotNull List<InputSuggestion> suggestions) {

    public static final InputHints NONE = new InputHints(false, List.of());

    public InputHints {
        suggestions = List.copyOf(suggestions);
    }

}
