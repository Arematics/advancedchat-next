package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The line above an open window: its tabs, a button for something new, free room to move it, the menu of the window and
 * a grip to resize it.
 */
class TabBar {

    static final int HEIGHT = 16;

    private static final int MARGIN = 2;
    private static final int PADDING = 5;
    private static final int GAP = 2;
    private static final int TAB_HEIGHT = 11;
    private static final int TEXT_TOP = 4;
    private static final int RADIUS = 3;
    private static final int LINE_HEIGHT = 2;
    private static final int BUTTON_WIDTH = 12;

    /** Always left free, so a window full of tabs can still be moved. A single tab moves its window itself. */
    private static final int HANDLE_WIDTH = 10;

    private static final int LOGO_HEIGHT = 12;
    private static final int MAX_LOGO_WIDTH = 40;
    private static final int MIN_WIDTH_FOR_LOGO = 100;

    private final Bounds bounds;
    private final boolean locked;
    private final UiTheme theme;
    private final int logoWidth;
    private final List<Item> items = new ArrayList<>();
    private final int addX;
    private final int menuX;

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
        this.menuX = bounds.right() - (locked ? 1 : 2) * BUTTON_WIDTH;

        boolean hasLogo = theme.logo() != null && window.width() >= MIN_WIDTH_FOR_LOGO;
        this.logoWidth = hasLogo ? theme.logo().widthFor(LOGO_HEIGHT, MAX_LOGO_WIDTH) : 0;
        int start = bounds.x() + MARGIN;
        int handle = labels.size() == 1 ? 0 : HANDLE_WIDTH;
        int room = menuX - logoWidth - handle - BUTTON_WIDTH - start;
        List<Chip> chips = labels.stream().map(label -> Chip.ofCount(label.unread, measurer)).toList();
        List<Integer> widths = new ArrayList<>();
        for (int index = 0; index < labels.size(); index++) {
            Chip chip = chips.get(index);
            int name = measurer.width(labels.get(index).name, TextStyle.EMPTY);
            widths.add(2 * PADDING + name + (chip == null ? 0 : chip.width()));
        }
        int wanted = widths.stream().mapToInt(width -> width + GAP).sum();
        int widest = wanted <= room ? Integer.MAX_VALUE : room / labels.size() - GAP;
        int x = start;
        for (int index = 0; index < labels.size(); index++) {
            int width = Math.max(1, Math.min(widest, widths.get(index)));
            items.add(new Item(labels.get(index), chips.get(index), x, width));
            x += width + GAP;
        }
        this.addX = x;
    }

    /** @param pointerX outside of the bar if nothing should react to the mouse */
    void draw(@NotNull Canvas canvas, boolean current, int pointerX, int pointerY) {
        canvas.fill(bounds.x(), bounds.y(), bounds.width(), HEIGHT, theme.background());
        String pointed = tabAt(pointerX, pointerY);
        items.forEach(item -> drawTab(canvas, item, current, item.label.tab.equals(pointed)));

        drawPointed(canvas, addX, isAdd(pointerX, pointerY));
        int middle = bounds.y() + MARGIN + TAB_HEIGHT / 2;
        canvas.fill(addX + 3, middle, 5, 1, Palette.MUTED_TEXT);
        canvas.fill(addX + 5, middle - 2, 1, 5, Palette.MUTED_TEXT);

        if (logoWidth > 0) {
            canvas.picture(theme.logo(), menuX - logoWidth, bounds.y() + MARGIN, logoWidth, LOGO_HEIGHT);
        }
        drawPointed(canvas, menuX, isMenu(pointerX, pointerY));
        for (int dot = -1; dot <= 1; dot++) {
            canvas.fill(menuX + 5, middle + dot * 3, 1, 1, Palette.TEXT);
        }
        if (!locked) drawGrip(canvas, isGrip(pointerX, pointerY) ? Palette.TEXT : Palette.MUTED_TEXT);
    }

    /** Shows where a held tab would go. */
    void drawDrop(@NotNull Canvas canvas, int pointerX, @NotNull String dropped) {
        int position = positionAt(pointerX, dropped);
        List<Item> others = items.stream().filter(item -> !item.label.tab.equals(dropped)).toList();
        int x = position < others.size() ? others.get(position).x - GAP
                                         : others.isEmpty() ? bounds.x() : others.getLast().right();
        canvas.fill(x, bounds.y() + 1, 2, HEIGHT - 2, theme.accent());
    }

    /** @return the tab at the point, or null */
    @Nullable String tabAt(int x, int y) {
        if (!bounds.contains(x, y)) return null;
        return items.stream()
                .filter(item -> x >= item.x && x < item.right())
                .map(item -> item.label.tab)
                .findFirst().orElse(null);
    }

    boolean isAdd(int x, int y) {
        return bounds.contains(x, y) && x >= addX && x < Math.min(menuX, addX + BUTTON_WIDTH);
    }

    boolean isMenu(int x, int y) {
        return bounds.contains(x, y) && x >= menuX && x < menuX + BUTTON_WIDTH;
    }

    boolean isGrip(int x, int y) {
        return !locked && bounds.contains(x, y) && x >= bounds.right() - BUTTON_WIDTH;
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

    private void drawTab(Canvas canvas, Item item, boolean current, boolean pointed) {
        Label label = item.label;
        int top = bounds.y() + MARGIN;
        if (label.active || pointed) {
            int color = label.active ? theme.controlPointed() : theme.control();
            canvas.box(item.x, top, item.width, TAB_HEIGHT, RADIUS, color);
        }
        if (label.active) {
            int line = current ? theme.accent() : theme.controlPointed();
            canvas.fill(item.x + RADIUS, bounds.y() + HEIGHT - LINE_HEIGHT, item.width - 2 * RADIUS, LINE_HEIGHT, line);
        }

        int textColor = label.active || pointed || label.unread > 0 ? Palette.TEXT : Palette.MUTED_TEXT;
        int chipWidth = item.chip == null ? 0 : item.chip.width();
        int nameWidth = Math.max(0, item.width - PADDING - (chipWidth == 0 ? 2 : chipWidth + 1));
        canvas.clipped(item.x + PADDING, top, nameWidth, TAB_HEIGHT, () ->
                canvas.label(label.name, item.x + PADDING, bounds.y() + TEXT_TOP, textColor));
        if (item.chip == null || chipWidth > item.width) return;
        item.chip.draw(canvas, item.right() - chipWidth - 1, top + 1, theme);
    }

    private void drawPointed(Canvas canvas, int x, boolean pointed) {
        if (pointed) canvas.box(x, bounds.y() + MARGIN, BUTTON_WIDTH - 1, TAB_HEIGHT, RADIUS, theme.control());
    }

    private void drawGrip(Canvas canvas, int color) {
        int right = bounds.right() - 3;
        int top = bounds.y() + 4;
        canvas.fill(right - 6, top, 6, 1, color);
        canvas.fill(right - 1, top + 1, 1, 5, color);
    }

    record Label(@NotNull String tab, @NotNull String name, int unread, boolean active) {

    }

    private record Item(Label label, @Nullable Chip chip, int x, int width) {

        private int right() {
            return x + width;
        }

    }

}
