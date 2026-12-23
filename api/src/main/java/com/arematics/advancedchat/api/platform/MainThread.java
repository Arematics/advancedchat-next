package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/** The thread of the game. Everything in the chat belongs to it. */
public interface MainThread {

    /** Runs the task on the thread of the game, at once if this already is it. */
    void execute(@NotNull Runnable task);

}
