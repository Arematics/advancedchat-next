package com.arematics.advancedchat.core.layout;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;

/** What the windows need from the rest of the mod. */
public interface LayoutActions {

    void save(@NotNull Layout layout);

    /** Opens the editor of a tab and its window. */
    void edit(@NotNull String tab);

    void openFilters();

    void openSettings();

    /** @return whether the filter with this id finds the message */
    boolean finds(@NotNull String filter, @NotNull ChatMessage message);

    @NotNull ChatTab createTab();

    /** @return a text in the language of the game */
    @NotNull String text(@NotNull String key);

    /** @return the name to show, also for a tab without an own one */
    @NotNull String nameOf(@NotNull ChatTab tab);

    /** @param writeCommand puts the start of a command into the input of the chat */
    @NotNull List<MenuEntry> menuOf(@NotNull ChatMessage message, @NotNull Consumer<String> writeCommand);

}
