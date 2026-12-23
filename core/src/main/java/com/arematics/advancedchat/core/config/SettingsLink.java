package com.arematics.advancedchat.core.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record SettingsLink(@NotNull String id, @Nullable String page, @NotNull Runnable open) {

}
