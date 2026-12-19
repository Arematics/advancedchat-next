package com.arematics.advancedchat.core.server;

import java.util.List;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import org.jetbrains.annotations.NotNull;

/** Puts the tabs of a server next to those of the player. */
final class ServerTabs {

    private ServerTabs() {
    }

    /**
     * Tabs stay where the player has moved them. Those the server does not offer any more disappear.
     *
     * @param keep whether tabs that exist already stay as the player has changed them
     */
    static @NotNull Layout merge(@NotNull Layout layout, @NotNull List<ChatTab> tabs, boolean keep) {
        Layout merged = layout;
        String active = layout.windows().getFirst().active();
        for (ChatTab tab : tabs) {
            if (merged.tab(tab.id()) == null) {
                merged = merged.add(tab, 0);
            } else if (!keep) {
                merged = merged.update(tab);
            }
        }
        // Adding a tab shows it, but the player has not asked for that
        merged = merged.activate(active);

        List<String> offered = tabs.stream().map(ChatTab::id).toList();
        for (ChatTab tab : layout.tabs()) {
            boolean outdated = tab.id().startsWith(ServerConfig.ID_PREFIX) && !offered.contains(tab.id());
            if (outdated) merged = merged.remove(tab.id());
        }
        return merged;
    }

}
