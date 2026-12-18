package com.arematics.advancedchat.core.layout;

import java.util.List;
import java.util.stream.IntStream;
import org.jetbrains.annotations.NotNull;

/** Pulls edges that are almost aligned together. */
final class Snapping {

    private static final int DISTANCE = 5;

    private Snapping() {
    }

    static @NotNull Bounds move(@NotNull Bounds moved, @NotNull List<Bounds> others, int screenWidth) {
        int[] columns = columns(others, screenWidth);
        int[] rows = rows(others);
        int x = moved.x() + nearest(columns, moved.x(), moved.right());
        int y = moved.y() + nearest(rows, moved.y(), moved.bottom());
        return new Bounds(x, y, moved.width(), moved.height());
    }

    /** Only the upper right corner moves. */
    static @NotNull Bounds resize(@NotNull Bounds resized, @NotNull List<Bounds> others, int screenWidth) {
        int width = resized.width() + nearest(columns(others, screenWidth), resized.right());
        int difference = nearest(rows(others), resized.y());
        return new Bounds(resized.x(), resized.y() + difference, width, resized.height() - difference);
    }

    private static int[] columns(List<Bounds> others, int screenWidth) {
        return IntStream.concat(
                IntStream.of(0, screenWidth), others.stream().flatMapToInt(other -> IntStream.of(other.x(), other.right()))
        ).toArray();
    }

    private static int[] rows(List<Bounds> others) {
        return IntStream.concat(
                IntStream.of(0), others.stream().flatMapToInt(other -> IntStream.of(other.y(), other.bottom()))
        ).toArray();
    }

    /** @return how far to go to the closest line, or 0 if none is close */
    private static int nearest(int[] lines, int... edges) {
        int best = DISTANCE + 1;
        for (int line : lines) {
            for (int edge : edges) {
                if (Math.abs(line - edge) < Math.abs(best)) best = line - edge;
            }
        }
        return Math.abs(best) > DISTANCE ? 0 : best;
    }

}
