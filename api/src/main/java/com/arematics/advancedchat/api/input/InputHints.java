package com.arematics.advancedchat.api.input;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/**
 * Suggestions for one position in the input, the best one first. All replace the same part of the text.
 *
 * @param automatic shows the list while typing; otherwise it waits for the tab key. An open list takes the arrow keys,
 *                  which normally bring back earlier messages, so only open it for text that clearly asks for it.
 */
public record InputHints(boolean automatic, @NotNull List<InputSuggestion> suggestions) {

    public static final InputHints NONE = new InputHints(false, List.of());

    public InputHints {
        suggestions = List.copyOf(suggestions);
    }

}
