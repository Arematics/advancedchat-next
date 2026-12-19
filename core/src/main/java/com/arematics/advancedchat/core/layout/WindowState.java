package com.arematics.advancedchat.core.layout;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @param tabs      ids in the order shown
 * @param active    id of the visible tab
 * @param placement null to stay where vanilla shows its chat, following the options of the game
 * @param locked    whether it cannot be moved or resized by accident
 */
public record WindowState(
        @NotNull List<String> tabs,
        @NotNull String active,
        @Nullable Placement placement,
        boolean locked
) {

    public WindowState {
        tabs = List.copyOf(tabs);
    }

    static @NotNull WindowState of(@NotNull String tab, @Nullable Placement placement) {
        return new WindowState(List.of(tab), tab, placement, false);
    }

    public @NotNull WindowState withPlacement(@Nullable Placement placement) {
        return new WindowState(tabs, active, placement, locked);
    }

    public @NotNull WindowState withLocked(boolean locked) {
        return new WindowState(tabs, active, placement, locked);
    }

    @NotNull WindowState withActive(@NotNull String active) {
        return new WindowState(tabs, active, placement, locked);
    }

    /** Keeps the visible tab if it still exists. */
    @NotNull WindowState withTabs(@NotNull List<String> tabs) {
        String visible = tabs.contains(active) || tabs.isEmpty() ? active : tabs.getFirst();
        return new WindowState(tabs, visible, placement, locked);
    }

}
