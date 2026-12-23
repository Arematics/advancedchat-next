package com.arematics.advancedchat.api.config;

import org.jetbrains.annotations.NotNull;

/** @param key unique and stable, since it is written to the settings file, for example "time.enabled" */
public record Setting<T>(@NotNull String key, @NotNull SettingType<T> type, @NotNull T defaultValue) {

}
