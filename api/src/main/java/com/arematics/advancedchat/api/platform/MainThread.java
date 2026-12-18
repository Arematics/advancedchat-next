package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

public interface MainThread {

    void execute(@NotNull Runnable task);

}
