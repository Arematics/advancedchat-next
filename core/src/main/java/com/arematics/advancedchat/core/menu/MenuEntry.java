package com.arematics.advancedchat.core.menu;

import org.jetbrains.annotations.NotNull;

public record MenuEntry(@NotNull String text, @NotNull Runnable action) {

}
