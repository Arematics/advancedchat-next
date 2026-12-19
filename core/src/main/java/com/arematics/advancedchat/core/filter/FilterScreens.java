package com.arematics.advancedchat.core.filter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.SearchText;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/**
 * Opens the screens for filters and gives them what they need.
 *
 * @param store saves the filters, they already apply
 */
public record FilterScreens(
        @NotNull UiScreens screens,
        @NotNull Filters filters,
        @NotNull MessageHistory history,
        @NotNull Translator translator,
        @NotNull TextMeasurer measurer,
        @NotNull ClientActions actions,
        @NotNull Notifier notifier,
        @NotNull FilterTabs tabs,
        @NotNull Symbols symbols,
        @NotNull Consumer<List<ChatFilter>> store
) {

    private static final int MAX_NAME = 24;

    /** @param scope where the filters count, shown in the title */
    public void open(@NotNull String scope) {
        FilterListScreen.open(this, form().text("list.title") + " · " + scope, filters.list(), true, this::apply);
    }

    /** Edits a new filter that finds this message. It is kept even if it changes nothing, a tab can still use it. */
    public void openNew(@NotNull ChatMessage message) {
        // New filters come last, so they get the text as it is shown now
        String text = SearchText.of(message.display()).text();
        String name = Symbols.shorten(text);
        ChatFilter created = ChatFilter.create(name.substring(0, Math.min(MAX_NAME, name.length())), text);
        FilterEditor.open(this, created, message, true, saved -> {
            List<ChatFilter> changed = new ArrayList<>(filters.list());
            int index = changed.stream().map(ChatFilter::id).toList().indexOf(saved.id());
            if (index >= 0) {
                changed.set(index, saved);
            } else {
                changed.add(saved);
                notifier.showToast(ChatText.of(form().text("saved")), ChatText.of(form().text("saved.where")));
            }
            apply(changed);
        }, () -> apply(filters.list().stream().filter(filter -> !filter.id().equals(created.id())).toList()));
    }

    private void apply(List<ChatFilter> changed) {
        if (changed.equals(filters.list())) return;

        filters.set(changed);
        store.accept(filters.list());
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

    @NotNull ChatMessage message(@NotNull String text) {
        ChatText shown = symbols.show(text, TextStyle.EMPTY);
        return ChatMessage.received(shown, MessageSource.SERVER, Instant.now(), null, null, null);
    }

}
