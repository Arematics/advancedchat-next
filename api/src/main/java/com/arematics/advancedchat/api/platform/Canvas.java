package com.arematics.advancedchat.api.platform;

import java.util.UUID;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;
import org.jetbrains.annotations.NotNull;

/** Drawing surface for views that cannot be described as {@code UiNode}s, above all the chat lines. */
public interface Canvas {

    void fill(int x, int y, int width, int height, int argb);

    /** Fills a rectangle whose color changes from the top to the bottom. */
    void gradient(int x, int y, int width, int height, int top, int bottom);

    /** @param argb color of spans without an own color; its alpha applies to the whole text */
    void text(@NotNull ChatText text, int x, int y, int argb);

    /** Text of a control, without a shadow. It never reacts to the mouse by itself. */
    default void label(@NotNull String text, int x, int y, int argb) {
        label(ChatText.of(text), x, y, argb);
    }

    /** @param argb color of spans without an own color */
    void label(@NotNull ChatText text, int x, int y, int argb);

    /** Draws the trust marker of a message and explains it to a player who points at it. */
    void indicator(@NotNull NativeHandle indicator, int x, int y, int width, int height, float opacity);

    /** Fills a rectangle with round corners. Half of the height as radius makes a pill or a circle. */
    void box(int x, int y, int width, int height, int radius, int argb);

    /** Draws the head of a player. It may look like a default skin, for example until the right one is loaded. */
    void head(@NotNull UUID player, int x, int y, int size, float opacity);

    void picture(@NotNull Picture picture, int x, int y, int width, int height);

    /**
     * Draws with an own origin and scale.
     *
     * @param pointed whether texts in it react to the mouse; false for everything covered by something else
     */
    void layer(double x, double y, double scale, boolean pointed, @NotNull Consumer<Canvas> drawing);

    /** Restricts everything drawn by the task to the given area. */
    void clipped(int x, int y, int width, int height, @NotNull Runnable drawing);

}
