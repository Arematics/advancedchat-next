package com.arematics.advancedchat.core.layout;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @param tabs      ids in the order shown
 * @param active    id of the visible tab
 * @param placement null to stay where vanilla shows its chat, following the options of the game
 * @param scale     percent of the chat scale of the game
 * @param locked    whether it cannot be moved or resized by accident
 */
public record WindowState(
        @NotNull List<String> tabs,
        @NotNull String active,
        @Nullable Placement placement,
        int scale,
        boolean locked
) {

    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;

    public WindowState {
        tabs = List.copyOf(tabs);
        scale = Math.clamp(scale, MIN_SCALE, MAX_SCALE);
    }

    static @NotNull WindowState of(@NotNull String tab, @Nullable Placement placement) {
        return new WindowState(List.of(tab), tab, placement, 100, false);
    }

    public @NotNull WindowState withPlacement(@Nullable Placement placement) {
        return new WindowState(tabs, active, placement, scale, locked);
    }

    public @NotNull WindowState withScale(int scale) {
        return new WindowState(tabs, active, placement, scale, locked);
    }

    public @NotNull WindowState withLocked(boolean locked) {
        return new WindowState(tabs, active, placement, scale, locked);
    }

    @NotNull WindowState withActive(@NotNull String active) {
        return new WindowState(tabs, active, placement, scale, locked);
    }

    /** Keeps the visible tab if it still exists. */
    @NotNull WindowState withTabs(@NotNull List<String> tabs) {
        String visible = tabs.contains(active) || tabs.isEmpty() ? active : tabs.getFirst();
        return new WindowState(tabs, visible, placement, scale, locked);
    }

}
