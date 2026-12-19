package com.arematics.advancedchat.core.layout;

import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatFrame;
import org.jetbrains.annotations.NotNull;

/**
 * Where a window is in the current frame.
 *
 * @param bounds with the tab bar
 * @param bottom exact lower edge of the newest line
 * @param area   its lower edge is always 0
 */
record WindowView(@NotNull Bounds bounds, double bottom, double scale, @NotNull ChatArea area) {

    /** Room next to the text for trust marker and scroll bar. */
    static final int INDENT = 4;
    private static final int MARGINS = 12;

    /** Scaling back and forth must not cost a line. */
    private static final double TOLERANCE = 0.001;

    /** @param percent text size of the visible tab */
    static @NotNull WindowView of(@NotNull WindowState state, int percent, @NotNull ChatFrame frame) {
        ChatArea vanilla = frame.area();
        double scale = frame.scale() * percent / 100.0;
        if (state.placement() != null) {
            Bounds bounds = state.placement().bounds(frame.screenWidth(), frame.screenHeight());
            ChatArea area = area(vanilla, bounds.width(), bounds.height() - TabBar.HEIGHT, scale);
            return new WindowView(bounds, bounds.bottom(), scale, area);
        }

        double width = (vanilla.width() + MARGINS) * (double) frame.scale();
        double height = vanilla.lines() * vanilla.lineHeight() * (double) frame.scale();
        double bottom = vanilla.bottom() * (double) frame.scale();
        int top = Math.max(0, (int) Math.floor(bottom - height) - TabBar.HEIGHT);
        Bounds bounds = new Bounds(0, top, (int) Math.ceil(width), (int) Math.ceil(bottom) - top);
        return new WindowView(bounds, bottom, scale, area(vanilla, width, height, scale));
    }

    private static ChatArea area(ChatArea vanilla, double width, double height, double scale) {
        return new ChatArea(
                Math.max(1, (int) (width / scale + TOLERANCE) - MARGINS),
                0,
                Math.max(1, (int) (height / scale / vanilla.lineHeight() + TOLERANCE)),
                vanilla.lineHeight(),
                vanilla.textOffset(),
                vanilla.textOpacity(),
                vanilla.backgroundOpacity(),
                vanilla.focused()
        );
    }

}
