package com.arematics.advancedchat.core.config;

import org.jetbrains.annotations.NotNull;

/** An entry below the pages that opens a screen of its own. Needs the text {@code advancedchat.page.<id>}. */
public record SettingsLink(@NotNull String id, @NotNull Runnable open) {

}
