package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/** Texts in the language of the game. */
@FunctionalInterface
public interface Translator {

    @NotNull String translate(@NotNull String key, @NotNull Object... arguments);

}
