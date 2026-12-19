package com.arematics.advancedchat.core.input;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import com.arematics.advancedchat.api.extension.SuggestionSource;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import com.arematics.advancedchat.api.platform.ChatInput;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.core.ColorCodes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Asks all sources for suggestions. The first one that knows something wins, so a list never mixes different things. */
public class InputAssistant implements ChatInput {

    private final Map<String, SuggestionSource> sources = new LinkedHashMap<>();
    private final Shortcodes shortcodes;
    private final BooleanSupplier completing;
    private final BooleanSupplier coloring;
    private final BiConsumer<String, RuntimeException> onFailure;

    /**
     * @param completing whether shortcodes are replaced
     * @param coloring   whether color codes are shown in their color
     * @param onFailure  gets the id of a source that failed; it is not asked again
     */
    public InputAssistant(
            @NotNull Shortcodes shortcodes,
            @NotNull BooleanSupplier completing,
            @NotNull BooleanSupplier coloring,
            @NotNull BiConsumer<String, RuntimeException> onFailure
    ) {
        this.shortcodes = shortcodes;
        this.completing = completing;
        this.coloring = coloring;
        this.onFailure = onFailure;
        register("shortcodes", completing, shortcodes);
    }

    public void register(@NotNull String id, @NotNull BooleanSupplier enabled, @NotNull SuggestionSource source) {
        SuggestionSource previous = sources.putIfAbsent(
                id, (text, cursor) -> enabled.getAsBoolean() ? source.suggest(text, cursor) : InputHints.NONE
        );
        if (previous != null) throw new IllegalArgumentException("Already registered: " + id);
    }

    @Override
    public @NotNull InputHints suggest(@NotNull String text, int cursor) {
        for (Map.Entry<String, SuggestionSource> source : sources.entrySet()) {
            try {
                InputHints hints = source.getValue().suggest(text, cursor);
                if (!hints.suggestions().isEmpty()) return hints;
            } catch (RuntimeException exception) {
                // Typing must always work, and the same error for every letter helps nobody
                source.setValue((ignored, position) -> InputHints.NONE);
                onFailure.accept(source.getKey(), exception);
            }
        }
        return InputHints.NONE;
    }

    @Override
    public @Nullable InputSuggestion complete(@NotNull String text, int cursor) {
        return completing.getAsBoolean() ? shortcodes.complete(text, cursor) : null;
    }

    @Override
    public @Nullable ChatText decorate(@NotNull String text) {
        return coloring.getAsBoolean() ? ColorCodes.preview(text) : null;
    }

}
