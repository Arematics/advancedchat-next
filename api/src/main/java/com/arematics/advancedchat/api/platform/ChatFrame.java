package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/**
 * Everything a {@link ChatDisplay} has to know to draw one frame. Sizes and positions are GUI pixels.
 *
 * @param scale chat scale chosen in the game
 * @param area  where vanilla shows its chat, in scaled pixels
 */
public record ChatFrame(
        int screenWidth,
        int screenHeight,
        int pointerX,
        int pointerY,
        float scale,
        @NotNull ChatArea area
) {

}
