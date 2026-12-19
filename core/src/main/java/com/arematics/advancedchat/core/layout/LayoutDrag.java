package com.arematics.advancedchat.core.layout;

import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A tab or window held with the mouse. */
class LayoutDrag {

    /** A click with a shaky hand must not move anything. */
    private static final int THRESHOLD = 4;
    private static final int LABEL_PADDING = 4;
    private static final int LABEL_HEIGHT = 13;

    private final Kind kind;
    private final @Nullable String tab;
    private final String name;
    private final Bounds start;
    private final List<Bounds> others;
    private final int startX;
    private final int startY;
    private boolean started;

    private LayoutDrag(
            Kind kind,
            @Nullable String tab,
            String name,
            Bounds start,
            List<Bounds> others,
            int startX,
            int startY
    ) {
        this.name = name;
        this.kind = kind;
        this.tab = tab;
        this.start = start;
        this.others = others;
        this.startX = startX;
        this.startY = startY;
    }

    static @NotNull LayoutDrag ofTab(@NotNull String tab, @NotNull String name, @NotNull Bounds window, int x, int y) {
        return new LayoutDrag(Kind.TAB, tab, name, window, List.of(), x, y);
    }

    static @NotNull LayoutDrag ofWindow(@NotNull Bounds window, @NotNull List<Bounds> others, int x, int y) {
        return new LayoutDrag(Kind.WINDOW, null, "", window, others, x, y);
    }

    static @NotNull LayoutDrag ofSize(@NotNull Bounds window, @NotNull List<Bounds> others, int x, int y) {
        return new LayoutDrag(Kind.SIZE, null, "", window, others, x, y);
    }

    boolean started() {
        return started;
    }

    /** @return id of the held tab, or null if a window is held */
    @Nullable String tab() {
        return tab;
    }

    /** @return the new place of the window, or null if it stays */
    @Nullable Placement moveTo(int x, int y, @NotNull ChatFrame frame) {
        int byX = x - startX;
        int byY = y - startY;
        started |= Math.abs(byX) >= THRESHOLD || Math.abs(byY) >= THRESHOLD;
        if (!started || kind == Kind.TAB) return null;

        int screenWidth = frame.screenWidth();
        Bounds bounds = kind == Kind.WINDOW
                ? Snapping.move(new Bounds(start.x() + byX, start.y() + byY, start.width(), start.height()),
                                others, screenWidth)
                : Snapping.resize(resized(byX, byY, screenWidth), others, screenWidth);
        return Placement.of(bounds, screenWidth, frame.screenHeight());
    }

    /** The held tab at the mouse. */
    void draw(
            @NotNull Canvas canvas,
            @NotNull ChatFrame frame,
            @NotNull TextMeasurer measurer,
            @NotNull UiTheme theme
    ) {
        int x = frame.pointerX() + LABEL_PADDING;
        int y = frame.pointerY();
        int width = measurer.width(name, TextStyle.EMPTY) + 2 * LABEL_PADDING;
        canvas.box(x, y, width, LABEL_HEIGHT, LABEL_PADDING, theme.accent());
        canvas.label(name, x + LABEL_PADDING, y + 3, theme.onAccent());
    }

    private Bounds resized(int byX, int byY, int screenWidth) {
        int widest = Math.max(Placement.MIN_WIDTH, screenWidth - start.x());
        int width = Math.clamp(start.width() + byX, Placement.MIN_WIDTH, widest);
        int smallest = Placement.MIN_HEIGHT + TabBar.HEIGHT;
        int height = Math.clamp(start.height() - byY, smallest, Math.max(smallest, start.bottom()));
        return new Bounds(start.x(), start.bottom() - height, width, height);
    }

    private enum Kind {

        TAB,
        WINDOW,
        SIZE

    }

}
