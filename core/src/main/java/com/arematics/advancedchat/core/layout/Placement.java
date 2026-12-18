package com.arematics.advancedchat.core.layout;

import org.jetbrains.annotations.NotNull;

/**
 * Where a window is. The position is a share of the free room, so a window at an edge stays there when the size of the
 * game changes.
 *
 * @param x      0 is the left edge, 1 the right one
 * @param y      0 is the upper edge, 1 the lower one
 * @param width  GUI pixels
 * @param height GUI pixels without the tab bar
 */
public record Placement(double x, double y, int width, int height) {

    static final int MIN_WIDTH = 80;
    static final int MIN_HEIGHT = 27;

    /** Keeps the input line free. */
    private static final int BOTTOM_MARGIN = 16;

    public Placement {
        x = Math.clamp(x, 0, 1);
        y = Math.clamp(y, 0, 1);
        width = Math.max(MIN_WIDTH, width);
        height = Math.max(MIN_HEIGHT, height);
    }

    /** @param bounds may reach beyond the screen */
    static @NotNull Placement of(@NotNull Bounds bounds, int screenWidth, int screenHeight) {
        return new Placement(
                share(bounds.x(), screenWidth - bounds.width()),
                share(bounds.y(), screenHeight - BOTTOM_MARGIN - bounds.height()),
                bounds.width(), bounds.height() - TabBar.HEIGHT
        );
    }

    /** @return the window with its tab bar */
    @NotNull Bounds bounds(int screenWidth, int screenHeight) {
        int room = screenHeight - BOTTOM_MARGIN;
        int shownWidth = Math.min(width, screenWidth);
        int shownHeight = Math.min(height + TabBar.HEIGHT, room);
        return new Bounds(
                (int) Math.round(x * (screenWidth - shownWidth)), (int) Math.round(y * (room - shownHeight)),
                shownWidth, shownHeight
        );
    }

    private static double share(int position, int room) {
        return room <= 0 ? 0 : (double) position / room;
    }

}
