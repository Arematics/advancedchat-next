package com.arematics.advancedchat.ui;

import org.jetbrains.annotations.NotNull;

/** Free room at the four sides of something. */
public record Insets(int top, int bottom, int left, int right) {

    public static final Insets NONE = all(0);

    public static @NotNull Insets all(int size) {
        return new Insets(size, size, size, size);
    }

    public static @NotNull Insets left(int size) {
        return new Insets(0, 0, size, 0);
    }

    public static @NotNull Insets right(int size) {
        return new Insets(0, 0, 0, size);
    }

    public int horizontal() {
        return left + right;
    }

    public int vertical() {
        return top + bottom;
    }

}
