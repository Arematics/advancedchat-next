package com.arematics.advancedchat.platform;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.input.InputHints;
import com.arematics.advancedchat.api.input.InputSuggestion;
import com.arematics.advancedchat.api.platform.ChatInput;
import com.arematics.advancedchat.api.text.ChatText;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.gui.components.EditBox;
import org.jetbrains.annotations.NotNull;

/** Connects a {@link ChatInput} with the chat input and the suggestion list of the game. */
public class InputAdapter {

    private final ChatInput input;
    private final TextConverter converter;

    public InputAdapter(@NotNull ChatInput input, @NotNull TextConverter converter) {
        this.input = input;
        this.converter = converter;
    }

    /** @param vanilla asked if we have nothing to offer */
    public @NotNull CompletableFuture<Suggestions> suggest(
            @NotNull EditBox box,
            @NotNull Supplier<CompletableFuture<Suggestions>> vanilla
    ) {
        List<InputSuggestion> found = hints(box).suggestions();
        if (found.isEmpty()) return vanilla.get();

        InputSuggestion first = found.getFirst();
        List<Suggestion> entries = found.stream().<Suggestion>map(InputEntry::new).toList();
        // Suggestions.create would sort them by their text, which says nothing for symbols
        return CompletableFuture.completedFuture(
                new Suggestions(StringRange.between(first.start(), first.end()), entries)
        );
    }

    /** Whether the list opens without the tab key. */
    public boolean opensList(@NotNull EditBox box) {
        return !box.getValue().startsWith("/") && hints(box).automatic();
    }

    /** Replaces text that is completely typed. */
    public void complete(@NotNull EditBox box) {
        InputSuggestion completed = input.complete(box.getValue(), box.getCursorPosition());
        if (completed == null) return;

        box.setCursorPosition(completed.end());
        box.setHighlightPos(completed.start());
        box.insertText(completed.text());
    }

    public void decorate(@NotNull EditBox box) {
        box.addFormatter((part, offset) -> {
            ChatText text = input.decorate(box.getValue());
            if (text == null) return null;
            return converter.toComponent(text.slice(offset, offset + part.length())).getVisualOrderText();
        });
    }

    private InputHints hints(EditBox box) {
        return input.suggest(box.getValue(), box.getCursorPosition());
    }

}
