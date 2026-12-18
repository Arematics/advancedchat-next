package com.arematics.advancedchat.api.ui;

import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/** Port implemented by the adapter of the UI library. */
public interface UiScreens {

    @NotNull UiView open(@NotNull ChatText title, @NotNull UiNode root, @NotNull UiHandler handler);

}
