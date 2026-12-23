package com.arematics.advancedchat.core.layout;

import org.jetbrains.annotations.NotNull;

public record Placement(double x, double y, int width, int height, double widthShare, double heightShare) {

    static final int MIN_WIDTH = 80;
    static final int MIN_HEIGHT = 27;

    static final int BOTTOM_MARGIN = 16;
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

    public static @NotNull Placement ofShares(double x, double y, double width, double height) {
        return new Placement(x, y, 0, 0, width, height);
    }

    static @NotNull Placement of(@NotNull Bounds bounds, int screenWidth, int screenHeight) {
        return new Placement(
                share(bounds.x(), screenWidth - bounds.width()),
                share(bounds.y(), screenHeight - BOTTOM_MARGIN - bounds.height()),
                bounds.width(), bounds.height() - TabBar.HEIGHT
        );
    }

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
