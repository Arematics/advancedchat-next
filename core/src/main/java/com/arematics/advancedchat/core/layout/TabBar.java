package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The line above an open window: its tabs, a button for a new one, free room to move it and a grip to resize it. */
class TabBar {

    static final int HEIGHT = 12;

    private static final int PADDING = 4;
    private static final int GAP = 1;
    private static final int ADD_WIDTH = 11;
    private static final int GRIP_WIDTH = 9;

    /** Always left free, so a window full of tabs can still be moved. */
    private static final int HANDLE_WIDTH = 12;

    private static final int OPACITY = 0x80000000;
    private static final int ACTIVE_COLOR = 0x30FFFFFF;
    private static final int LOGO_HEIGHT = 10;
    private static final int MAX_LOGO_WIDTH = 40;
    private static final int MIN_WIDTH_FOR_LOGO = 100;
    private static final int RADIUS = 3;
    private static final int MARK_HEIGHT = 2;

    private final Bounds bounds;
    private final boolean locked;
    private final UiTheme theme;
    private final int logoWidth;
    private final List<Item> items = new ArrayList<>();
    private final int addX;

    TabBar(
            @NotNull Bounds window,
            boolean locked,
            @NotNull List<Label> labels,
            @NotNull TextMeasurer measurer,
            @NotNull UiTheme theme
    ) {
        this.theme = theme;
        this.bounds = new Bounds(window.x(), window.y(), window.width(), HEIGHT);
        this.locked = locked;

        boolean hasLogo = theme.logo() != null && window.width() >= MIN_WIDTH_FOR_LOGO;
        this.logoWidth = hasLogo ? theme.logo().widthFor(LOGO_HEIGHT, MAX_LOGO_WIDTH) : 0;
        int room = bounds.width() - ADD_WIDTH - HANDLE_WIDTH - GRIP_WIDTH - logoWidth;
        int wanted = labels.stream().mapToInt(label -> width(label, measurer) + GAP).sum();
        int widest = wanted <= room ? Integer.MAX_VALUE : room / labels.size() - GAP;
        int x = bounds.x();
        for (Label label : labels) {
            int width = Math.max(1, Math.min(widest, width(label, measurer)));
            items.add(new Item(label, x, width));
            x += width + GAP;
        }
        this.addX = x;
    }

    void draw(@NotNull Canvas canvas, boolean current) {
        int y = bounds.y();
        canvas.fill(bounds.x(), y, bounds.width(), HEIGHT, OPACITY | theme.background() & 0xFFFFFF);
        for (Item item : items) {
            Label label = item.label;
            if (label.active) {
                int mark = current ? theme.accent() : Palette.MUTED_TEXT;
                canvas.box(item.x, y, item.width, HEIGHT, RADIUS, ACTIVE_COLOR);
                canvas.box(item.x + PADDING, y + HEIGHT - MARK_HEIGHT, item.width - 2 * PADDING, MARK_HEIGHT, 1, mark);
            }
            canvas.clipped(item.x, y, item.width, HEIGHT, () -> canvas.text(
                    text(label), item.x + PADDING, y + 1, label.active ? Palette.TEXT : Palette.MUTED_TEXT
            ));
        }
        canvas.text(ChatText.of("+"), addX + 3, y + 2, Palette.MUTED_TEXT);
        if (logoWidth > 0) {
            canvas.picture(theme.logo(), bounds.right() - GRIP_WIDTH - logoWidth, y + 1, logoWidth, LOGO_HEIGHT);
        }
        if (!locked) drawGrip(canvas);
    }

    /** @return the tab at the point, or null */
    @Nullable String tabAt(int x, int y) {
        if (!bounds.contains(x, y)) return null;
        return items.stream()
                .filter(item -> x >= item.x && x < item.x + item.width)
                .map(item -> item.label.tab)
                .findFirst().orElse(null);
    }

    boolean isAdd(int x, int y) {
        return bounds.contains(x, y) && x >= addX && x < addX + ADD_WIDTH;
    }

    boolean isGrip(int x, int y) {
        return bounds.contains(x, y) && x >= bounds.right() - GRIP_WIDTH;
    }

    boolean contains(int x, int y) {
        return bounds.contains(x, y);
    }

    /** @return where a tab dropped here belongs, not counting the dropped one itself */
    int positionAt(int x, @NotNull String dropped) {
        return (int) items.stream()
                .filter(item -> !item.label.tab.equals(dropped) && item.x + item.width / 2 < x)
                .count();
    }

    private void drawGrip(Canvas canvas) {
        int right = bounds.right() - 2;
        int top = bounds.y() + 2;
        canvas.fill(right - 5, top, 5, 1, Palette.MUTED_TEXT);
        canvas.fill(right - 1, top, 1, 5, Palette.MUTED_TEXT);
    }

    private int width(Label label, TextMeasurer measurer) {
        return 2 * PADDING + text(label).spans().stream()
                .mapToInt(span -> measurer.width(span.content(), span.style()))
                .sum();
    }

    private ChatText text(Label label) {
        ChatText name = ChatText.of(label.name);
        if (label.unread == 0) return name;

        String count = label.unread > 99 ? " 99+" : " " + label.unread;
        return name.append(ChatText.of(count, TextStyle.EMPTY.withColor(theme.accent() & 0xFFFFFF)));
    }

    record Label(@NotNull String tab, @NotNull String name, int unread, boolean active) {

    }

    private record Item(Label label, int x, int width) {

    }

}
