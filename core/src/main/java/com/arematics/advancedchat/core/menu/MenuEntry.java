package com.arematics.advancedchat.core.menu;

import org.jetbrains.annotations.NotNull;

/** @param text in the language of the game */
public record MenuEntry(@NotNull String text, @NotNull Runnable action) {

}
