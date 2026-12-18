package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.NotNull;

public interface UiHandler {

    void onClick(@NotNull String id);

    /** @param value the new value as text; toggles report "true" or "false", colors "#RRGGBB" */
    void onChange(@NotNull String id, @NotNull String value);

    default void onClose() {
    }

}
