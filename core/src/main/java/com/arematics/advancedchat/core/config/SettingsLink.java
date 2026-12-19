package com.arematics.advancedchat.core.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Opens a screen of its own. Needs the text {@code advancedchat.page.<id>}.
 *
 * @param page id of the page that shows it, which also needs the text {@code advancedchat.page.<id>.description}; null
 *             for an entry below the pages. There is only room for a few of them without scrolling.
 */
public record SettingsLink(@NotNull String id, @Nullable String page, @NotNull Runnable open) {

}
