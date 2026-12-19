package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

/**
 * Where and how chat lines are drawn. The canvas origin is the left edge of the text.
 *
 * @param width             available text width
 * @param bottom            lower edge of the newest line
 * @param lines             how many lines fit
 * @param lineHeight        distance between two lines
 * @param textOffset        distance from the lower edge of a line up to its text
 * @param textOpacity       0 to 1
 * @param backgroundOpacity 0 to 1
 * @param focused           whether the chat is open, so nothing fades out and scrolling is possible
 */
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
