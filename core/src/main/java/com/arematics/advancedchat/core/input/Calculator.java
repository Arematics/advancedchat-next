package com.arematics.advancedchat.core.input;

import java.util.List;
import com.arematics.advancedchat.api.extension.SuggestionSource;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import org.jetbrains.annotations.NotNull;

/** Continues "3*64=" with the result and replaces "[3*64]" by it. */
public class Calculator implements SuggestionSource {

    private static final String ALLOWED = "0123456789.,+-*/%^()×x ";

    @Override
    public @NotNull InputHints suggest(@NotNull String text, int cursor) {
        if (cursor == 0) return InputHints.NONE;

        return switch (text.charAt(cursor - 1)) {
            case '=' -> continued(text, cursor);
            case ']' -> replaced(text, cursor);
            default -> InputHints.NONE;
        };
    }

    private InputHints continued(String text, int cursor) {
        int end = cursor - 1;
        int start = end;
        while (start > 0 && ALLOWED.indexOf(text.charAt(start - 1)) >= 0) start--;
        // A letter directly before means the rest of a word such as "max 3" or "a+3"
        if (start > 0) start = text.indexOf(' ', start);

        // Numbers may stand before the calculation: "I have 5 3*64="
        while (start >= 0 && start < end) {
            String result = Calculation.solve(text.substring(start, end));
            if (result != null) return hint(new InputSuggestion(cursor, cursor, result));
            start = text.indexOf(' ', start + 1);
        }
        return InputHints.NONE;
    }

    private InputHints replaced(String text, int cursor) {
        int start = text.lastIndexOf('[', cursor - 1);
        String result = start < 0 ? null : Calculation.solve(text.substring(start + 1, cursor - 1));
        return result == null ? InputHints.NONE : hint(new InputSuggestion(start, cursor, result));
    }

    private static InputHints hint(InputSuggestion suggestion) {
        return new InputHints(true, List.of(suggestion));
    }

}
