package com.arematics.advancedchat.ui;

import org.jetbrains.annotations.NotNull;

/** Size of an {@link Element} along one axis. */
public record Length(@NotNull Kind kind, int value) {

    private static final Length CONTENT = new Length(Kind.CONTENT, 0);

    public static @NotNull Length fixed(int pixels) {
        return new Length(Kind.FIXED, pixels);
    }

    /** As large as what is inside. */
    public static @NotNull Length content() {
        return CONTENT;
    }

    /** A share of the whole room of the container, no matter what else is in there. */
    public static @NotNull Length fill(int percent) {
        return new Length(Kind.FILL, percent);
    }

    /** A share of the room that everything else in the container leaves free. */
    public static @NotNull Length expand(int percent) {
        return new Length(Kind.EXPAND, percent);
    }

    public boolean isContent() {
        return kind == Kind.CONTENT;
    }

    boolean isExpanding() {
        return kind == Kind.EXPAND;
    }

    int of(int space) {
        return kind == Kind.FIXED ? value : Math.round(value / 100f * space);
    }

    public enum Kind {

        FIXED,
        CONTENT,
        FILL,
        EXPAND

    }

}
