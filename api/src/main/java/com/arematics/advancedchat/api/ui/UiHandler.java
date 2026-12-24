package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.NotNull;

/** Reacts to what the player does on a screen. Ids are those of the {@link UiNode}s. */
public interface UiHandler {

    /** A button was pressed. */
    void onClick(@NotNull String id);

    /** @param value the new value as text; toggles report "true" or "false", colors "#RRGGBB" */
    void onChange(@NotNull String id, @NotNull String value);

    /** The screen disappears. Called again if it comes back after another screen was opened from it. */
    default void onClose() {
    }

}
