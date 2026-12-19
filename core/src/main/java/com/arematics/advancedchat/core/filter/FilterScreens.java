package com.arematics.advancedchat.core.filter;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Opens the screens for filters and gives them what they need. */
public record FilterScreens(
        @NotNull UiScreens screens,
        @NotNull Filters filters,
        @NotNull MessageHistory history,
        @NotNull Translator translator,
        @NotNull TextMeasurer measurer,
        @NotNull ClientActions actions,
        @NotNull Notifier notifier
) {

    /** @param onChange stores the filters, they already apply */
    public void open(@NotNull Consumer<List<ChatFilter>> onChange) {
        FilterListScreen.open(this, form().text("list.title"), filters.list(), changed -> {
            filters.set(changed);
            onChange.accept(changed);
        });
    }

    @NotNull Form form() {
        return new Form("advancedchat.filter", translator);
    }

    /** @return the newest message, or an example if there is none */
    @NotNull ChatMessage sample() {
        List<ChatMessage> messages = history.messages();
        if (!messages.isEmpty()) return messages.getLast();
        return message(translator.translate("advancedchat.preview.player"));
    }

    static @NotNull ChatMessage message(@NotNull String text) {
        return ChatMessage.received(ChatText.of(text), MessageSource.SERVER, Instant.now(), null, null, null);
    }

}
