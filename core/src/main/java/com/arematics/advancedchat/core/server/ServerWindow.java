package com.arematics.advancedchat.core.server;

import java.util.List;
import com.arematics.advancedchat.core.layout.Placement;
import org.jetbrains.annotations.NotNull;

/**
 * A window next to the first one of the player, or a place for that one.
 *
 * @param tabs ids of tabs of the same configuration, the first one is shown; empty for the first window of the player
 */
public record ServerWindow(@NotNull List<String> tabs, @NotNull Placement placement) {

    public ServerWindow {
        tabs = List.copyOf(tabs);
    }

    public boolean isMain() {
        return tabs.isEmpty();
    }

}
