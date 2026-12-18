package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/** Drawing surface for views that cannot be described as {@code UiNode}s, above all the chat lines. */
public interface Canvas {

    void fill(int x, int y, int width, int height, int argb);

    void text(@NotNull ChatText text, int x, int y, int argb);

    /** Restricts everything drawn by the task to the given area. */
    void clipped(int x, int y, int width, int height, @NotNull Runnable drawing);

}
