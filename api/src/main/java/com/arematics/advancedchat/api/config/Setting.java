package com.arematics.advancedchat.api.config;

import org.jetbrains.annotations.NotNull;

public record Setting<T>(@NotNull String key, @NotNull SettingType<T> type, @NotNull T defaultValue) {

}
