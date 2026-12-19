package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;

/** Everything the mouse can do with tabs and windows, for players who do not try out dragging. */
class TabMenu {

    private final ChatLayout chat;
    private final LayoutActions actions;

    TabMenu(@NotNull ChatLayout chat, @NotNull LayoutActions actions) {
        this.chat = chat;
        this.actions = actions;
    }

    @NotNull List<MenuEntry> ofTab(@NotNull String tab) {
        Layout layout = chat.layout();
        int index = layout.windowOf(tab);
        WindowState window = layout.windows().get(index);

        List<MenuEntry> entries = new ArrayList<>();
        entries.add(entry("edit", () -> actions.edit(tab)));
        if (window.tabs().size() > 1) entries.add(entry("detach", () -> chat.detach(tab)));
        if (index > 0) entries.add(entry("join", () -> chat.joinFirstWindow(tab)));
        entries.add(entry(window.locked() ? "unlock" : "lock", () -> chat.setLayout(
                chat.layout().update(index, window.withLocked(!window.locked()))
        )));
        entries.add(entry("filters", actions::openFilters));
        entries.add(entry("settings", actions::openSettings));
        return entries;
    }

    /** @param tab one of the window the new tab belongs to */
    @NotNull List<MenuEntry> ofNew(@NotNull String tab) {
        return List.of(
                entry("new_tab", () -> actions.edit(chat.create(tab))),
                entry("new_window", () -> {
                    String created = chat.create(tab);
                    chat.detach(created);
                    actions.edit(created);
                })
        );
    }

    private MenuEntry entry(String key, Runnable action) {
        return new MenuEntry(actions.text("advancedchat.tab.menu." + key), action);
    }

}
