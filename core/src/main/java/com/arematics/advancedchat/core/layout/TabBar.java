package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The line above an open window: its tabs, a button for something new, free room to move it, the menu of the window and
 * a grip to resize it. Tabs always show their whole name. If there are too many, arrows lead to the others.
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
    private static final int ARROW_WIDTH = 9;
    private static final int ARROW_HEIGHT = 5;

    /** Always left free, so a window full of tabs can still be moved. A single tab moves its window itself. */
    private static final int HANDLE_WIDTH = 10;

    private static final int LOGO_HEIGHT = 12;
    private static final int MAX_LOGO_WIDTH = 40;
    private static final int MIN_WIDTH_FOR_LOGO = 100;

    private final Bounds bounds;
    private final boolean locked;
    private final UiTheme theme;
    private final int logoWidth;
    private final List<Label> labels;
    private final List<Integer> widths = new ArrayList<>();
    /** Only the tabs that are visible. */
    private final List<Item> items = new ArrayList<>();
    private final boolean scrollable;
    private final int tabsRoom;
    private final int first;
    private final int leftX;
    private final int rightX;
    private final int addX;
    private final int menuX;

    /** @param wantedStart index of the first visible tab, or -1 to make sure that the active one is visible */
    TabBar(
            @NotNull Bounds window,
            boolean locked,
            @NotNull List<Label> labels,
            int wantedStart,
            @NotNull TextMeasurer measurer,
            @NotNull UiTheme theme
    ) {
        this.theme = theme;
        this.labels = labels;
        this.bounds = new Bounds(window.x(), window.y(), window.width(), HEIGHT);
        this.locked = locked;
        this.menuX = bounds.right() - (locked ? 1 : 2) * BUTTON_WIDTH;

        boolean hasLogo = theme.logo() != null && window.width() >= MIN_WIDTH_FOR_LOGO;
        this.logoWidth = hasLogo ? theme.logo().widthFor(LOGO_HEIGHT, MAX_LOGO_WIDTH) : 0;
        int start = bounds.x() + MARGIN;
        int handle = labels.size() == 1 ? 0 : HANDLE_WIDTH;
        int room = menuX - logoWidth - handle - BUTTON_WIDTH - start;
        List<Chip> chips = labels.stream().map(label -> Chip.ofCount(label.unread, measurer)).toList();
        for (int index = 0; index < labels.size(); index++) {
            Chip chip = chips.get(index);
            int name = measurer.width(labels.get(index).name, TextStyle.EMPTY);
            widths.add(2 * PADDING + name + (chip == null ? 0 : chip.width()));
        }
        this.scrollable = widths.stream().mapToInt(width -> width + GAP).sum() > room;
        this.tabsRoom = Math.max(1, scrollable ? room - 2 * ARROW_WIDTH : room);
        this.leftX = start;
        this.rightX = start + ARROW_WIDTH + tabsRoom;
        int wanted = wantedStart < 0 ? startShowing(0, active()) : wantedStart;
        this.first = Math.clamp(wanted, 0, lastStart());

        int x = scrollable ? start + ARROW_WIDTH : start;
        int end = x + tabsRoom;
        for (int index = first; index < labels.size() && (index == first || x + widths.get(index) <= end); index++) {
            int width = Math.min(widths.get(index), tabsRoom);
            items.add(new Item(labels.get(index), chips.get(index), x, width));
            x += width + GAP;
        }
        if (scrollable) x = rightX + ARROW_WIDTH;
        this.addX = x;
    }

    /** @param pointerX outside of the bar if nothing should react to the mouse */
    void draw(@NotNull Canvas canvas, boolean current, int pointerX, int pointerY) {
        canvas.fill(bounds.x(), bounds.y(), bounds.width(), HEIGHT, theme.background());
        String pointed = tabAt(pointerX, pointerY);
        items.forEach(item -> drawTab(canvas, item, current, item.label.tab.equals(pointed)));

        int pointedArrow = arrowAt(pointerX, pointerY);
        if (first > 0) drawArrow(canvas, -1, pointedArrow < 0);
        if (first + items.size() < labels.size()) drawArrow(canvas, 1, pointedArrow > 0);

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
        int position = visibleBefore(pointerX, dropped);
        List<Item> others = items.stream().filter(item -> !item.label.tab.equals(dropped)).toList();
        int x = position < others.size() ? others.get(position).x - GAP
                                         : others.isEmpty() ? leftX : others.getLast().right();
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

    boolean isScrollable() {
        return scrollable;
    }

    /** @return -1 for the arrow to the left, 1 for the one to the right, otherwise 0 */
    int arrowAt(int x, int y) {
        if (!scrollable || !bounds.contains(x, y)) return 0;
        if (x >= leftX && x < leftX + ARROW_WIDTH) return -1;
        return x >= rightX && x < rightX + ARROW_WIDTH ? 1 : 0;
    }

    /** @return the tab that comes first after moving on by some tabs */
    @NotNull String startAfter(int steps) {
        return labels.get(Math.clamp(first + steps, 0, lastStart())).tab;
    }

    /** @return the tab that has to come first so this one is visible, moving as little as possible */
    @NotNull String startShowing(@NotNull String tab) {
        return labels.get(startShowing(first, indexOf(tab))).tab;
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
        boolean isBefore = labels.subList(0, first).stream().anyMatch(label -> label.tab.equals(dropped));
        return first - (isBefore ? 1 : 0) + visibleBefore(x, dropped);
    }

    private int visibleBefore(int x, String dropped) {
        return (int) items.stream()
                .filter(item -> !item.label.tab.equals(dropped) && item.x + item.width / 2 < x)
                .count();
    }

    private int active() {
        return IntStream.range(0, labels.size()).filter(index -> labels.get(index).active).findFirst().orElse(0);
    }

    private int indexOf(String tab) {
        return IntStream.range(0, labels.size())
                .filter(index -> labels.get(index).tab.equals(tab))
                .findFirst().orElse(first);
    }

    private int startShowing(int start, int index) {
        if (index < start) return index;

        int wanted = start;
        while (wanted < index && widthOf(wanted, index) > tabsRoom) wanted++;
        return wanted;
    }

    /** @return the last start that leaves no room unused */
    private int lastStart() {
        return scrollable ? startShowing(0, labels.size() - 1) : 0;
    }

    private int widthOf(int from, int to) {
        return widths.subList(from, to + 1).stream().mapToInt(Integer::intValue).sum() + (to - from) * GAP;
    }

    /** Stands out if there is something unread in its direction. */
    private void drawArrow(Canvas canvas, int direction, boolean pointed) {
        List<Label> hidden = direction < 0 ? labels.subList(0, first)
                                           : labels.subList(first + items.size(), labels.size());
        boolean unread = hidden.stream().anyMatch(label -> label.unread > 0);
        int color = unread ? theme.accent() : pointed ? Palette.TEXT : Palette.MUTED_TEXT;
        int x = (direction < 0 ? leftX : rightX) + 3;
        int top = bounds.y() + MARGIN + (TAB_HEIGHT - ARROW_HEIGHT) / 2;
        int half = ARROW_HEIGHT / 2;
        for (int row = 0; row < ARROW_HEIGHT; row++) {
            int distance = Math.abs(row - half);
            canvas.fill(x + (direction < 0 ? distance : half - distance), top + row, 1, 1, color);
        }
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
