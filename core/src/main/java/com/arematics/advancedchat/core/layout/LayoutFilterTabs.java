package com.arematics.advancedchat.core.layout;

import java.util.List;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterTabs;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Lets the filter screens use the tabs of the chat. */
public class LayoutFilterTabs implements FilterTabs {

    private final ChatLayout chat;
    private final Translator translator;

    public LayoutFilterTabs(@NotNull ChatLayout chat, @NotNull Translator translator) {
        this.chat = chat;
        this.translator = translator;
    }

    @Override
    public @Nullable String tabOf(@NotNull ChatFilter filter) {
        return chat.layout().tabs().stream()
                .filter(tab -> tab.match() == TabMatch.FILTER && tab.filters().contains(filter.id()))
                .map(tab -> TabEditor.nameOf(tab, translator))
                .findFirst().orElse(null);
    }

    @Override
    public void create(@NotNull ChatFilter filter, @NotNull String name) {
        chat.add(ChatTab.create(name).withMatch(TabMatch.FILTER).withFilters(List.of(filter.id())));
    }

}
