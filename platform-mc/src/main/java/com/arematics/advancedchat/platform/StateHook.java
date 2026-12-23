package com.arematics.advancedchat.platform;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Lets the saved vanilla chat carry our messages while the player changes the server behind a proxy. */
public interface StateHook {

    void advancedchat$setRestore(@NotNull Runnable restore);

    @Nullable Runnable advancedchat$restore();

}
