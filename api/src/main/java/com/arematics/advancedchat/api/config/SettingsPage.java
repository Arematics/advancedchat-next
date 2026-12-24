package com.arematics.advancedchat.api.config;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/** Settings shown together. Names come from the language files: see {@code docs/architecture.md}. */
public record SettingsPage(@NotNull String id, @NotNull List<Setting<?>> settings) {

    public SettingsPage {
        settings = List.copyOf(settings);
    }

}
