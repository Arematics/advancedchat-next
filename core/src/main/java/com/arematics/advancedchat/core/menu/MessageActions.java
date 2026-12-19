package com.arematics.advancedchat.core.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.core.MessageHistory;
import org.jetbrains.annotations.NotNull;

/** What the player can do with a single message. */
public class MessageActions {

    private final ClientActions actions;
    private final MessageHistory history;
    private final Translator translator;
    private final Consumer<ChatMessage> createFilter;

    public MessageActions(
            @NotNull ClientActions actions,
            @NotNull MessageHistory history,
            @NotNull Translator translator,
            @NotNull Consumer<ChatMessage> createFilter
    ) {
        this.actions = actions;
        this.history = history;
        this.translator = translator;
        this.createFilter = createFilter;
    }

    /** @param writeCommand puts the start of a command into the input of the chat */
    public @NotNull List<MenuEntry> of(@NotNull ChatMessage message, @NotNull Consumer<String> writeCommand) {
        String shown = message.display().plain();
        String original = message.original().plain();

        List<MenuEntry> entries = new ArrayList<>();
        entries.add(entry("copy", () -> actions.copyToClipboard(shown)));
        if (!shown.equals(original)) entries.add(entry("copy_original", () -> actions.copyToClipboard(original)));
        if (message.sender() != null) {
            String name = message.sender().name();
            entries.add(entry("reply", () -> writeCommand.accept("/msg " + name + " "), name));
        }
        entries.add(entry("filter", () -> createFilter.accept(message)));
        entries.add(entry("remove", () -> history.remove(message)));
        return entries;
    }

    private MenuEntry entry(String key, Runnable action, Object... arguments) {
        return new MenuEntry(translator.translate("advancedchat.menu." + key, arguments), action);
    }

}
