package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Helps with the text in the chat input. The input itself stays the one of the game. */
public interface ChatInput {

    /** Not asked for commands, the game knows them better. */
    @NotNull InputHints suggest(@NotNull String text, int cursor);

    /** @return what to replace at once because it is completely typed, or null */
    @Nullable InputSuggestion complete(@NotNull String text, int cursor);

    /** @return the same letters with another look, or null to show them normally */
    @Nullable ChatText decorate(@NotNull String text);

}
