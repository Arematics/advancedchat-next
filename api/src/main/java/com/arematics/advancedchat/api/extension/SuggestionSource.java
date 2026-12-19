package com.arematics.advancedchat.api.extension;

import com.arematics.advancedchat.api.input.InputHints;
import org.jetbrains.annotations.NotNull;

/** Offers text while the player types a message. Called on the main thread for every typed letter, so it has to be fast. */
@FunctionalInterface
public interface SuggestionSource {

    /** @param cursor position in the text, from 0 to its length */
    @NotNull InputHints suggest(@NotNull String text, int cursor);

}
