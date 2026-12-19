package com.arematics.advancedchat.core.layout;

import org.jetbrains.annotations.NotNull;

/**
 * Where a window is. The position is a share of the free room, so a window at an edge stays there when the size of the
 * game changes.
 *
 * @param x           0 is the left edge, 1 the right one
 * @param y           0 is the upper edge, 1 the lower one
 * @param width       GUI pixels
 * @param height      GUI pixels without the tab bar
 * @param widthShare  share of the screen that is used instead of the width, or 0
 * @param heightShare share of the screen that is used instead of the height, or 0
 */
public record Placement(double x, double y, int width, int height, double widthShare, double heightShare) {

    static final int MIN_WIDTH = 80;
    static final int MIN_HEIGHT = 27;

    /** Keeps the input line free. */
    static final int BOTTOM_MARGIN = 16;
    /** Where the chat of the game ends. Somebody who cannot see the screen should not cover the hotbar. */
    private static final int HOTBAR_MARGIN = 40;

    public Placement {
        x = Math.clamp(x, 0, 1);
        y = Math.clamp(y, 0, 1);
        width = Math.max(MIN_WIDTH, width);
        height = Math.max(MIN_HEIGHT, height);
        widthShare = Math.clamp(widthShare, 0, 1);
        heightShare = Math.clamp(heightShare, 0, 1);
    }

    public Placement(double x, double y, int width, int height) {
        this(x, y, width, height, 0, 0);
    }

    /** For somebody who does not know the size of the screen. */
    public static @NotNull Placement ofShares(double x, double y, double width, double height) {
        return new Placement(x, y, 0, 0, width, height);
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
        int room = Math.max(MIN_HEIGHT, screenHeight - (heightShare > 0 ? HOTBAR_MARGIN : BOTTOM_MARGIN));
        int shownWidth = Math.min(Math.max(width, (int) Math.round(widthShare * screenWidth)), screenWidth);
        int wantedHeight = Math.max(height + TabBar.HEIGHT, (int) Math.round(heightShare * screenHeight));
        int shownHeight = Math.min(wantedHeight, room);
        return new Bounds(
                (int) Math.round(x * (screenWidth - shownWidth)), (int) Math.round(y * (room - shownHeight)),
                shownWidth, shownHeight
        );
    }

    private static double share(int position, int room) {
        return room <= 0 ? 0 : (double) position / room;
    }

}
