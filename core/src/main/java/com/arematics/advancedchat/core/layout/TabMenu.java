package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;

class TabMenu {

    private final ChatLayout chat;
    private final LayoutActions actions;

    TabMenu(@NotNull ChatLayout chat, @NotNull LayoutActions actions) {
        this.chat = chat;
        this.actions = actions;
    }

    @NotNull List<MenuEntry> ofTab(@NotNull String id) {
        Layout layout = chat.layout();
        ChatTab tab = Objects.requireNonNull(layout.tab(id));
        int window = layout.windowOf(id);

        List<MenuEntry> entries = new ArrayList<>();
        entries.add(entry("edit", () -> actions.edit(id)));
        entries.add(entry(tab.pinned() ? "unpin" : "pin", () -> chat.setLayout(
                chat.layout().update(tab.withPinned(!tab.pinned()))
        )));
        if (tab.pinned()) return entries;

        if (layout.windows().get(window).tabs().size() > 1) entries.add(entry("detach", () -> chat.detach(id)));
        if (window > 0) entries.add(entry("join", () -> chat.joinFirstWindow(id)));
        return entries;
    }

    @NotNull List<MenuEntry> ofWindow(@NotNull String visible) {
        Layout layout = chat.layout();
        int index = layout.windowOf(visible);
        WindowState window = layout.windows().get(index);

        List<MenuEntry> entries = new ArrayList<>();
        entries.add(entry("edit", () -> actions.edit(visible)));
        entries.add(entry(window.locked() ? "unlock" : "lock", () -> chat.setLayout(
                chat.layout().update(index, window.withLocked(!window.locked()))
        )));
        if (window.placement() != null && !window.locked()) {
            entries.add(entry("reset_place", () -> chat.setLayout(
                    chat.layout().update(index, window.withPlacement(null))
            )));
        }
        entries.add(entry("settings", actions::openSettings));
        return entries;
    }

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
