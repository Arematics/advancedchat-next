package com.arematics.advancedchat.api.ui;

import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Port implemented by the adapter of the UI library. */
public interface UiScreens {

    default @NotNull UiView open(@NotNull ChatText title, @NotNull UiNode root, @NotNull UiHandler handler) {
        return open(title, root, handler, null);
    }

    /** @param theme null for the one that is used everywhere at the moment */
    @NotNull UiView open(
            @NotNull ChatText title,
            @NotNull UiNode root,
            @NotNull UiHandler handler,
            @Nullable UiTheme theme
    );

    /** Opens a small panel that leaves the game around it visible. It is as high as its content. */
    @NotNull UiView openPanel(
            @NotNull ChatText title,
            @NotNull UiNode root,
            @NotNull UiHandler handler,
            @Nullable UiTheme theme,
            @NotNull PanelPlace place
    );

}
