package com.arematics.advancedchat.core.layout;

import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatDisplay;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.HistoryListener;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.menu.MenuEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ChatLayout implements ChatDisplay, HistoryListener {

    private static final int NEW_WIDTH = 200;
    private static final int NEW_HEIGHT = 106;
    private static final int MIN_NEW_WIDTH = 90;

    private static final float MIN_OPACITY = 0.3f;
    private static final float COVERING_OPACITY = 0.9f;
    private static final int DROP_OPACITY = 0x50000000;
    private static final int JUMP_MARGIN = 4;

    private final MessageHistory history;
    private final TextMeasurer measurer;
    private final InstantSource clock;
    private final LayoutActions actions;
    private final TabMenu tabMenu;
    private final Map<String, TabView> views = new HashMap<>();
    private Layout layout;
    private ChatStyle style;
    private UiTheme theme = UiTheme.DEFAULT;
    private Set<MessageSource> sources = EnumSet.allOf(MessageSource.class);
    private String current;
    private @Nullable ChatFrame frame;
    private @Nullable LayoutDrag drag;
    private @Nullable ChatMenu menu;
    private @Nullable String command;
    private final Set<String> barStarts = new HashSet<>();

    public ChatLayout(
            @NotNull MessageHistory history,
            @NotNull TextMeasurer measurer,
            @NotNull InstantSource clock,
            @NotNull ChatStyle style,
            @NotNull Layout layout,
            @NotNull LayoutActions actions
    ) {
        this.history = history;
        this.measurer = measurer;
        this.clock = clock;
        this.style = style;
        this.layout = layout;
        this.actions = actions;
        this.tabMenu = new TabMenu(this, actions);
        this.current = layout.windows().getFirst().active();
        updateFilters();
        updateActive();
    }

    public @NotNull Layout layout() {
        return layout;
    }

    public void setLayout(@NotNull Layout changed) {
        if (changed.equals(layout)) return;

        List<String> exclusive = exclusiveTabs();
        boolean sameTabs = changed.tabs().equals(layout.tabs());
        List<String> neighbors = currentWindow().tabs();
        layout = changed;
        closeMenu();
        if (layout.tab(current) == null) {
            drag = null;
            current = activeNextTo(neighbors);
        }
        if (!sameTabs || !exclusive.equals(exclusiveTabs())) updateFilters();
        updateActive();
        actions.save(layout);
    }

    private String activeNextTo(List<String> tabs) {
        return layout.windows().stream()
                .filter(window -> !Collections.disjoint(window.tabs(), tabs))
                .findFirst().orElse(layout.windows().getFirst()).active();
    }

    public void refreshTabs() {
        updateFilters();
    }

    @NotNull String create(@NotNull String neighbor) {
        ChatTab created = actions.createTab();
        add(created, neighbor);
        return created.id();
    }

    public void add(@NotNull ChatTab tab) {
        add(tab, current);
    }

    private void add(ChatTab tab, String neighbor) {
        setLayout(layout.add(tab, layout.windowOf(neighbor)));
        select(tab.id());
    }

    public void detach(@NotNull String tab) {
        if (frame == null) return;

        List<Bounds> windows = layout.windows().stream().map(window -> viewOf(window).bounds()).toList();
        Bounds source = windows.get(layout.windowOf(tab));
        int bottom = frame.screenHeight() - Placement.BOTTOM_MARGIN;
        int width = Math.min(source.width(), NEW_WIDTH);
        int beside = frame.screenWidth() - source.right();
        if (beside >= MIN_NEW_WIDTH) width = Math.min(width, beside);
        Bounds place = FreePlace.find(
                windows, width, Math.min(source.height(), NEW_HEIGHT), frame.screenWidth(), bottom
        );
        setLayout(layout.detach(tab, Placement.of(place, frame.screenWidth(), frame.screenHeight())));
        select(tab);
    }

    public @Nullable String showNeighbor(int step) {
        WindowState window = Stream.concat(Stream.of(currentWindow()), layout.windows().stream())
                .filter(candidate -> candidate.tabs().size() > 1)
                .findFirst().orElse(null);
        if (window == null) return null;

        List<String> tabs = window.tabs();
        return show(tabs.get(Math.floorMod(tabs.indexOf(window.active()) + step, tabs.size())));
    }

    public @Nullable String showNextUnread() {
        List<String> tabs = layout.windows().stream().flatMap(window -> window.tabs().stream()).toList();
        int start = tabs.indexOf(current) + 1;
        return IntStream.range(0, tabs.size())
                .mapToObj(index -> tabs.get((start + index) % tabs.size()))
                .filter(tab -> views.get(tab).unread() > 0)
                .findFirst().map(this::show).orElse(null);
    }

    private String show(String tab) {
        select(tab);
        views.get(tab).content().reveal();
        return nameOf(tab);
    }

    void joinFirstWindow(@NotNull String tab) {
        setLayout(layout.move(tab, 0, Integer.MAX_VALUE));
        select(tab);
    }

    public void setStyle(@NotNull ChatStyle style) {
        this.style = style;
        views.values().forEach(view -> view.content().setStyle(style));
    }

    public void setTheme(@NotNull UiTheme theme) {
        this.theme = theme;
    }

    @Override
    public void draw(@NotNull Canvas canvas, @NotNull ChatFrame frame) {
        this.frame = frame;
        boolean focused = frame.area().focused();
        if (!focused) {
            if (drag != null && drag.started() && drag.tab() == null) actions.save(layout);
            drag = null;
            closeMenu();
        }

        int pointed = focused && drag == null && menu == null ? windowAt(frame.pointerX(), frame.pointerY()) : -1;
        List<Bounds> behind = new ArrayList<>();
        for (int index : backToFront()) {
            WindowState window = layout.windows().get(index);
            WindowView view = viewOf(window);
            ChatWindow content = views.get(window.active()).content();
            double left = view.bounds().x() + WindowView.INDENT * view.scale();
            ChatArea area = focused ? view.area().withBackgroundOpacity(0) : view.area();
            boolean covering = behind.stream().anyMatch(view.bounds()::overlaps);
            behind.add(view.bounds());
            if (focused) drawBackground(canvas, view, covering ? COVERING_OPACITY : MIN_OPACITY);
            canvas.layer(left, view.bottom(), view.scale(), index == pointed, layer -> content.draw(layer, area));
            if (focused) {
                boolean isPointed = index == pointed;
                bar(window, view).draw(
                        canvas, window.active().equals(current),
                        isPointed ? frame.pointerX() : -1, isPointed ? frame.pointerY() : -1
                );
                drawJump(canvas, view, content);
                drawBorder(canvas, view.bounds());
            }
        }
        if (drag != null && drag.started() && drag.tab() != null) {
            drawDrop(canvas, drag.tab(), frame.pointerX(), frame.pointerY());
            drag.draw(canvas, frame, measurer, theme);
        }
        if (menu != null) menu.draw(canvas, frame, theme);
    }

    private void drawBackground(Canvas canvas, WindowView view, float minOpacity) {
        Bounds bounds = view.bounds();
        int alpha = Math.round(255 * Math.max(minOpacity, view.area().backgroundOpacity()));
        canvas.fill(
                bounds.x(), bounds.y() + TabBar.HEIGHT, bounds.width(), bounds.height() - TabBar.HEIGHT,
                alpha << 24 | style.background()
        );
    }

    private void drawJump(Canvas canvas, WindowView view, ChatWindow content) {
        if (!content.isScrolled()) return;

        Bounds place = jumpPlace(view, content);
        jump(content).draw(canvas, place.x(), place.y(), theme);
    }

    private Chip jump(ChatWindow content) {
        return Chip.of(content.unread() == 0 ? "↓" : "↓ " + Chip.countText(content.unread()), measurer);
    }

    private Bounds jumpPlace(WindowView view, ChatWindow content) {
        int width = jump(content).width();
        return new Bounds(
                view.bounds().right() - width - 2 * JUMP_MARGIN, view.bounds().bottom() - Chip.HEIGHT - JUMP_MARGIN,
                width, Chip.HEIGHT
        );
    }

    private void drawDrop(Canvas canvas, String tab, int x, int y) {
        TabBar bar = barAt(x, y);
        if (bar != null) {
            bar.drawDrop(canvas, x, tab);
            return;
        }

        Bounds place = Placement.of(dropPlace(x, y), frame.screenWidth(), frame.screenHeight())
                .bounds(frame.screenWidth(), frame.screenHeight());
        canvas.fill(place.x(), place.y(), place.width(), place.height(), DROP_OPACITY | theme.accent() & 0xFFFFFF);
        drawFrame(canvas, place, theme.accent());
    }

    @Override
    public void scroll(int lines) {
        closeMenu();
        if (scrollBar(lines)) return;

        int pointed = frame == null ? -1 : windowAt(frame.pointerX(), frame.pointerY());
        String tab = pointed < 0 ? current : layout.windows().get(pointed).active();
        views.get(tab).content().scroll(lines);
    }

    @Override
    public void scrollToEnd() {
        views.values().forEach(view -> view.content().scrollToEnd());
    }

    @Override
    public void showOnly(@NotNull Set<MessageSource> sources) {
        if (this.sources.equals(sources)) return;

        this.sources = Set.copyOf(sources);
        updateFilters();
    }

    @Override
    public boolean press(int x, int y, boolean primary) {
        if (frame == null) return false;
        if (menu != null && pressMenu(x, y, primary)) return true;

        int index = windowAt(x, y);
        if (index < 0) return false;

        WindowState window = layout.windows().get(index);
        WindowView view = viewOf(window);
        TabBar bar = bar(window, view);
        if (!bar.contains(x, y)) {
            ChatWindow content = views.get(window.active()).content();
            if (primary && content.isScrolled() && jumpPlace(view, content).contains(x, y)) {
                content.scrollToEnd();
                return true;
            }
            if (!primary) return openMenu(window, view, x, y);
            select(window.active());
            return false;
        }
        String tab = bar.tabAt(x, y);
        if (!primary || bar.isMenu(x, y)) {
            openMenu(tab == null ? tabMenu.ofWindow(window.active()) : tabMenu.ofTab(tab), x, y);
            return true;
        }
        int arrow = bar.arrowAt(x, y);
        if (arrow != 0) {
            setBarStart(window, bar.startAfter(arrow));
            return true;
        }
        if (bar.isAdd(x, y)) {
            openMenu(tabMenu.ofNew(window.active()), x, y);
            return true;
        }
        pressBar(bar, window, tab, x, y);
        return true;
    }

    @Override
    public boolean drag(int x, int y) {
        if (drag == null || frame == null) return false;

        Placement placement = drag.moveTo(x, y, frame);
        if (placement != null) layout = layout.update(windowOfCurrent(), currentWindow().withPlacement(placement));
        return true;
    }

    @Override
    public boolean release(int x, int y) {
        LayoutDrag finished = drag;
        drag = null;
        if (finished == null || frame == null || !finished.started()) return finished != null;

        if (finished.tab() == null) {
            actions.save(layout);
        } else {
            drop(finished.tab(), x, y);
        }
        return true;
    }

    @Override
    public @NotNull String startInput(@NotNull String input) {
        if (command != null) {
            String written = input.startsWith("/") ? command : command + input;
            command = null;
            return written;
        }
        boolean untouched = input.isBlank()
                            || layout.tabs().stream().anyMatch(tab -> tab.startInput().equals(input));
        return untouched ? Objects.requireNonNull(layout.tab(current)).startInput() : input;
    }

    @Override
    public void onAdded(@NotNull ChatMessage message) {
        forEachView(view -> view.onAdded(message));
    }

    @Override
    public void onChanged(@NotNull ChatMessage message) {
        forEachView(view -> view.onChanged(message));
    }

    @Override
    public void onRemoved(@NotNull ChatMessage message) {
        forEachView(view -> view.onRemoved(message));
        if (menu != null && menu.belongsTo(message)) closeMenu();
    }

    private boolean openMenu(WindowState window, WindowView view, int x, int y) {
        ChatWindow content = views.get(window.active()).content();
        ChatMessage message = content.messageAt(view.area(), (y + 0.5 - view.bottom()) / view.scale());
        if (message == null) return false;

        menu = new ChatMenu(message, actions.menuOf(message, text -> command = text), x, y, measurer);
        content.mark(message);
        return true;
    }

    private void openMenu(List<MenuEntry> entries, int x, int y) {
        menu = new ChatMenu(null, entries, x, y, measurer);
    }

    private boolean pressMenu(int x, int y, boolean primary) {
        ChatMenu pressed = menu;
        boolean inside = pressed.contains(x, y, frame);
        if (inside && !primary) return true;

        closeMenu();
        if (inside) pressed.choose(y, frame);
        return primary;
    }

    private void closeMenu() {
        if (menu == null) return;

        menu = null;
        views.values().forEach(view -> view.content().mark(null));
    }

    private void pressBar(TabBar bar, WindowState window, @Nullable String tab, int x, int y) {
        select(tab == null ? window.active() : tab);
        boolean locked = currentWindow().locked();
        boolean movesWindow = tab == null || currentWindow().tabs().size() == 1;
        if (movesWindow && locked || tab != null && isPinned(tab)) return;

        Bounds bounds = viewOf(currentWindow()).bounds();
        List<Bounds> others = layout.windows().stream()
                .filter(other -> !other.tabs().contains(current))
                .map(other -> viewOf(other).bounds())
                .toList();
        if (tab != null) {
            drag = LayoutDrag.ofTab(tab, nameOf(tab), bounds, x, y);
        } else if (bar.isGrip(x, y)) {
            drag = LayoutDrag.ofSize(bounds, others, x, y);
        } else {
            drag = LayoutDrag.ofWindow(bounds, others, x, y);
        }
    }

    private void select(String tab) {
        current = tab;
        setLayout(layout.activate(tab));
        if (frame == null) return;

        WindowState window = currentWindow();
        TabBar bar = bar(window, viewOf(window));
        if (bar.isScrollable()) {
            setBarStart(window, bar.startShowing(tab));
        } else {
            window.tabs().forEach(barStarts::remove);
        }
    }

    private boolean scrollBar(int lines) {
        TabBar bar = frame == null ? null : barAt(frame.pointerX(), frame.pointerY());
        if (bar == null || !bar.isScrollable()) return false;

        WindowState window = layout.windows().get(windowAt(frame.pointerX(), frame.pointerY()));
        setBarStart(window, bar.startAfter(-Integer.signum(lines)));
        return true;
    }

    private void setBarStart(WindowState window, String tab) {
        window.tabs().forEach(barStarts::remove);
        barStarts.add(tab);
    }

    private void drop(String tab, int x, int y) {
        TabBar bar = barAt(x, y);
        if (bar != null) {
            setLayout(layout.move(tab, windowAt(x, y), bar.positionAt(x, tab)));
            return;
        }
        setLayout(layout.detach(tab, Placement.of(dropPlace(x, y), frame.screenWidth(), frame.screenHeight())));
    }

    private @Nullable TabBar barAt(int x, int y) {
        int index = windowAt(x, y);
        if (index < 0) return null;

        WindowState window = layout.windows().get(index);
        TabBar bar = bar(window, viewOf(window));
        return bar.contains(x, y) ? bar : null;
    }

    private Bounds dropPlace(int x, int y) {
        Bounds source = viewOf(currentWindow()).bounds();
        boolean moved = currentWindow().tabs().size() == 1;
        return new Bounds(
                x - TabBar.HEIGHT, y - TabBar.HEIGHT / 2,
                moved ? source.width() : Math.min(source.width(), NEW_WIDTH),
                moved ? source.height() : Math.min(source.height(), NEW_HEIGHT)
        );
    }

    private void drawBorder(Canvas canvas, Bounds bounds) {
        if (theme.border() != null) drawFrame(canvas, bounds, theme.border());
    }

    private void drawFrame(Canvas canvas, Bounds bounds, int color) {
        canvas.fill(bounds.x(), bounds.y(), bounds.width(), 1, color);
        canvas.fill(bounds.x(), bounds.y() + bounds.height(), bounds.width(), 1, color);
        canvas.fill(bounds.x(), bounds.y() + 1, 1, bounds.height() - 1, color);
        canvas.fill(bounds.right() - 1, bounds.y() + 1, 1, bounds.height() - 1, color);
    }

    private String nameOf(String tab) {
        return actions.nameOf(Objects.requireNonNull(layout.tab(tab)));
    }

    private boolean isPinned(String tab) {
        return Objects.requireNonNull(layout.tab(tab)).pinned();
    }

    private int windowOfCurrent() {
        return layout.windowOf(current);
    }

    private WindowState currentWindow() {
        return layout.windows().get(windowOfCurrent());
    }

    private int windowAt(int x, int y) {
        for (int index : backToFront().reversed()) {
            if (viewOf(layout.windows().get(index)).bounds().contains(x, y)) return index;
        }
        return -1;
    }

    private List<Integer> backToFront() {
        List<WindowState> windows = layout.windows();
        return IntStream.range(0, windows.size()).boxed()
                .sorted(Comparator.comparingInt((Integer index) ->
                        viewOf(windows.get(index)).bounds().area()).reversed())
                .toList();
    }

    private TabBar bar(WindowState window, WindowView view) {
        List<TabBar.Label> labels = window.tabs().stream().map(id -> new TabBar.Label(
                id, nameOf(id), views.get(id).unread(), id.equals(window.active()), isPinned(id)
        )).toList();
        int start = IntStream.range(0, window.tabs().size())
                .filter(index -> barStarts.contains(window.tabs().get(index)))
                .findFirst().orElse(-1);
        return new TabBar(view.bounds(), window.locked(), labels, start, measurer, theme);
    }

    private List<String> exclusiveTabs() {
        return layout.windows().stream()
                .flatMap(window -> window.tabs().stream())
                .filter(id -> Objects.requireNonNull(layout.tab(id)).exclusive())
                .toList();
    }

    private void updateFilters() {
        Map<String, TabFilter> filters = new HashMap<>();
        layout.tabs().forEach(tab -> filters.put(tab.id(), new TabFilter(tab, actions::finds)));
        List<String> exclusive = exclusiveTabs();

        views.keySet().retainAll(filters.keySet());
        for (ChatTab tab : layout.tabs()) {
            TabFilter own = filters.get(tab.id());
            List<TabFilter> before = exclusive.stream()
                    .takeWhile(id -> !id.equals(tab.id()))
                    .map(filters::get)
                    .toList();
            Predicate<ChatMessage> shown = message -> sources.contains(message.source()) && own.test(message)
                    && before.stream().noneMatch(other -> other.test(message));
            views.computeIfAbsent(tab.id(), id -> createView()).setFilter(shown);
        }
    }

    private void updateActive() {
        Instant now = clock.instant();
        List<String> active = layout.windows().stream().map(WindowState::active).toList();
        views.forEach((tab, view) -> view.setActive(active.contains(tab), now));
    }

    private TabView createView() {
        return new TabView(new ChatWindow(history, measurer, clock, style), clock.instant());
    }

    private void forEachView(Consumer<TabView> task) {
        new ArrayList<>(views.values()).forEach(task);
    }

    @NotNull List<Bounds> windowsIn(@NotNull ChatFrame frame) {
        return layout.windows().stream().map(window -> viewOf(window, frame).bounds()).toList();
    }

    private WindowView viewOf(WindowState window) {
        return viewOf(window, frame);
    }

    private WindowView viewOf(WindowState window, ChatFrame frame) {
        return WindowView.of(window, Objects.requireNonNull(layout.tab(window.active())).scale(), frame);
    }

}
