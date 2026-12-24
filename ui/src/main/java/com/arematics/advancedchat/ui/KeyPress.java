package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;

/** @param event the event of the game, for {@link TextBox} */
public record KeyPress(@NotNull Key key, boolean shift, boolean control, boolean alt, @NotNull NativeHandle event) {

    /** The keys that mean something to more than the text inputs. */
    public enum Key {

        TAB,
        /** Enter or space. */
        SELECT,
        LEFT,
        RIGHT,
        UP,
        DOWN,
        PAGE_UP,
        PAGE_DOWN,
        OTHER;

        boolean isArrow() {
            return this == LEFT || this == RIGHT || this == UP || this == DOWN;
        }

    }

}
