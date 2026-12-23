package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

public record ChatArea(
        int width,
        int bottom,
        int lines,
        int lineHeight,
        int textOffset,
        float textOpacity,
        float backgroundOpacity,
        boolean focused
) {

    public @NotNull ChatArea withBackgroundOpacity(float opacity) {
        return new ChatArea(width, bottom, lines, lineHeight, textOffset, textOpacity, opacity, focused);
    }

}
