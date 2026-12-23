package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.NotNull;

/** Finds room for a small panel, so it does not cover what the player should look at. Asked again all the time. */
@FunctionalInterface
public interface PanelPlace {

    @NotNull Position find(int screenWidth, int screenHeight, int width, int height);

    record Position(int x, int y) {

    }

}
