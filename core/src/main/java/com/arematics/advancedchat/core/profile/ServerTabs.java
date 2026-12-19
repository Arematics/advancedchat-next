package com.arematics.advancedchat.core.profile;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerWindow;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Puts the tabs and windows of a server next to those of the player. */
final class ServerTabs {

    private ServerTabs() {
    }

    /**
     * Tabs stay where the player has moved them, unless the server wants them somewhere else than before. Those it does
     * not offer any more disappear.
     *
     * @param before the configuration the layout was made with, or null
     * @param keep   whether tabs that exist already stay as the player has changed them
     */
    static @NotNull Layout merge(
            @NotNull Layout layout,
            @Nullable ServerConfig before,
            @NotNull ServerConfig config,
            boolean keep
    ) {
        Layout merged = layout;
        String active = layout.windows().getFirst().active();
        Set<String> misplaced = new HashSet<>();
        for (ChatTab tab : config.tabs()) {
            String id = tab.id();
            if (merged.tab(id) == null) {
                merged = merged.add(tab, 0);
                if (config.placementOf(id) != null) misplaced.add(id);
                continue;
            }
            if (keep) continue;

            merged = merged.update(tab.withChoicesOf(merged.tab(id)));
            Placement previous = before == null ? null : before.placementOf(id);
            if (!Objects.equals(previous, config.placementOf(id))) misplaced.add(id);
        }
        for (ChatTab tab : config.tabs()) {
            boolean toFirst = misplaced.contains(tab.id()) && config.placementOf(tab.id()) == null;
            if (toFirst) merged = merged.move(tab.id(), merged.windowOf(active), Integer.MAX_VALUE);
        }
        for (ServerWindow window : config.windows()) {
            if (!window.isMain()) merged = place(merged, window, misplaced);
        }
        Placement main = config.mainPlacement();
        boolean mainChanged = before == null || !keep && !Objects.equals(before.mainPlacement(), main);
        if (mainChanged && (before != null || main != null)) {
            merged = merged.update(0, merged.windows().getFirst().withPlacement(main));
        }
        // Adding a tab shows it, but the player has not asked for that
        merged = merged.activate(active);

        List<String> offered = config.tabs().stream().map(ChatTab::id).toList();
        for (ChatTab tab : layout.tabs()) {
            boolean outdated = tab.id().startsWith(ServerConfig.ID_PREFIX) && !offered.contains(tab.id());
            if (outdated) merged = merged.remove(tab.id());
        }
        return merged;
    }

    /** Uses the window of the tabs that are in the right place already, wherever the player has moved it. */
    private static Layout place(Layout layout, ServerWindow window, Set<String> misplaced) {
        String neighbor = window.tabs().stream().filter(tab -> !misplaced.contains(tab)).findFirst().orElse(null);
        String shown = neighbor == null
                ? window.tabs().getFirst()
                : layout.windows().get(layout.windowOf(neighbor)).active();
        Layout placed = layout;
        for (String tab : window.tabs()) {
            if (!misplaced.contains(tab)) continue;

            placed = neighbor == null
                    ? placed.detach(tab, window.placement())
                    : placed.move(tab, placed.windowOf(neighbor), Integer.MAX_VALUE);
            if (neighbor == null) neighbor = tab;
        }
        return placed.activate(shown);
    }

}
