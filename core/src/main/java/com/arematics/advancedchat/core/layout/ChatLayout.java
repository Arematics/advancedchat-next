package com.arematics.advancedchat.core.layout;

import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatDisplay;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.HistoryListener;
import com.arematics.advancedchat.core.MessageHistory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shows all windows and lets the player arrange them with the mouse while the chat is open. */
public class ChatLayout implements ChatDisplay, HistoryListener {

    /** Small enough not to cover the window the tab comes from. */
    private static final int NEW_WIDTH = 200;
    private static final int NEW_HEIGHT = 102;

    private static final int SIZE_COLOR = 0x28000000;

    private final MessageHistory history;
    private final TextMeasurer measurer;
    private final InstantSource clock;
    private final LayoutActions actions;
    private final Map<String, TabView> views = new HashMap<>();
    private Layout layout;
    private ChatStyle style;
    private UiTheme theme = UiTheme.DEFAULT;
    private Set<MessageSource> sources = EnumSet.allOf(MessageSource.class);
    private String current;
    private @Nullable ChatFrame frame;
    private @Nullable LayoutDrag drag;
    private @Nullable MessageMenu menu;
    private @Nullable String command;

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
        this.current = layout.windows().getFirst().active();
        updateFilters();
        updateActive();
    }

    public @NotNull Layout layout() {
        return layout;
    }

    /** Shows and stores a changed layout. */
    public void setLayout(@NotNull Layout changed) {
        if (changed.equals(layout)) return;

        boolean sameTabs = changed.tabs().equals(layout.tabs());
        layout = changed;
        if (layout.tab(current) == null) current = layout.windows().getLast().active();
        if (!sameTabs) updateFilters();
        updateActive();
        actions.save(layout);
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
            drag = null;
            closeMenu();
        }

        int pointed = focused && drag == null && menu == null ? windowAt(frame.pointerX(), frame.pointerY()) : -1;
        for (int index : backToFront()) {
            WindowState window = layout.windows().get(index);
            WindowView view = WindowView.of(window, frame);
            ChatWindow content = views.get(window.active()).content();
            double left = view.bounds().x() + WindowView.INDENT * view.scale();
            if (focused) showSize(canvas, view.bounds());
            canvas.layer(left, view.bottom(), view.scale(), index == pointed, layer -> content.draw(layer, view.area()));
            if (focused) {
                bar(window, view).draw(canvas, window.active().equals(current));
                drawBorder(canvas, view.bounds());
            }
        }
        if (drag != null) drag.draw(canvas, frame);
        if (menu != null) menu.draw(canvas, frame, theme);
    }

    /** A window with few messages would otherwise look smaller than it is. */
    private void showSize(Canvas canvas, Bounds bounds) {
        canvas.fill(bounds.x(), bounds.y() + TabBar.HEIGHT, bounds.width(), bounds.height() - TabBar.HEIGHT, SIZE_COLOR);
    }

    @Override
    public void scroll(int lines) {
        closeMenu();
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
        WindowView view = WindowView.of(window, frame);
        TabBar bar = bar(window, view);
        if (!bar.contains(x, y)) {
            if (!primary) return openMenu(window, view, x, y);
            select(window.active());
            return false;
        }
        String tab = bar.tabAt(x, y);
        if (!primary) {
            actions.edit(tab == null ? window.active() : tab);
            return true;
        }
        pressBar(bar, window, tab, x, y);
        return true;
    }

    @Override
    public boolean drag(int x, int y) {
        if (drag == null || frame == null) return false;

        Placement placement = drag.moveTo(x, y, frame);
        // Only shown for now, the result is stored once the button is released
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
            // Ordinary text becomes the message, another command would make no sense in it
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

        menu = new MessageMenu(message, actions.menuOf(message, text -> command = text), x, y, measurer);
        content.mark(message);
        return true;
    }

    /** @return false if the click belongs to what is below, so a right click opens the next menu at once */
    private boolean pressMenu(int x, int y, boolean primary) {
        MessageMenu pressed = menu;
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
        if (bar.isAdd(x, y)) {
            ChatTab created = actions.createTab();
            setLayout(layout.add(created, layout.windowOf(window.active())));
            select(created.id());
            actions.edit(created.id());
            return;
        }

        select(tab == null ? window.active() : tab);
        if (currentWindow().locked()) return;

        Bounds bounds = WindowView.of(currentWindow(), frame).bounds();
        List<Bounds> others = layout.windows().stream()
                .filter(other -> !other.tabs().contains(current))
                .map(other -> WindowView.of(other, frame).bounds())
                .toList();
        if (tab != null) {
            drag = LayoutDrag.ofTab(tab, nameOf(tab), bounds, x, y);
        } else if (bar.isGrip(x, y)) {
            drag = LayoutDrag.ofSize(bounds, others, x, y);
        } else {
            drag = LayoutDrag.ofWindow(bounds, others, x, y);
        }
    }

    /** Shows a tab and makes it the one new input belongs to. */
    private void select(String tab) {
        current = tab;
        setLayout(layout.activate(tab));
    }

    /** On a tab bar the tab joins that window, everywhere else it gets its own one. */
    private void drop(String tab, int x, int y) {
        int target = windowAt(x, y);
        if (target >= 0) {
            WindowState window = layout.windows().get(target);
            TabBar bar = bar(window, WindowView.of(window, frame));
            if (bar.contains(x, y)) {
                setLayout(layout.move(tab, target, bar.positionAt(x, tab)));
                return;
            }
        }

        Bounds source = WindowView.of(currentWindow(), frame).bounds();
        boolean moved = currentWindow().tabs().size() == 1;
        Bounds bounds = new Bounds(
                x - TabBar.HEIGHT, y - TabBar.HEIGHT / 2,
                moved ? source.width() : Math.min(source.width(), NEW_WIDTH),
                moved ? source.height() : Math.min(source.height(), NEW_HEIGHT)
        );
        setLayout(layout.detach(tab, Placement.of(bounds, frame.screenWidth(), frame.screenHeight())));
    }

    private void drawBorder(Canvas canvas, Bounds bounds) {
        if (theme.border() == null) return;

        int color = theme.border();
        // The newest line ends right at the bottom, so that side is below the window
        canvas.fill(bounds.x(), bounds.y(), bounds.width(), 1, color);
        canvas.fill(bounds.x(), bounds.y() + bounds.height(), bounds.width(), 1, color);
        canvas.fill(bounds.x(), bounds.y() + 1, 1, bounds.height() - 1, color);
        canvas.fill(bounds.right() - 1, bounds.y() + 1, 1, bounds.height() - 1, color);
    }

    private String nameOf(String tab) {
        return actions.nameOf(Objects.requireNonNull(layout.tab(tab)));
    }

    private int windowOfCurrent() {
        return layout.windowOf(current);
    }

    private WindowState currentWindow() {
        return layout.windows().get(windowOfCurrent());
    }

    /** @return index of the front window at the point, or -1 */
    private int windowAt(int x, int y) {
        for (int index : backToFront().reversed()) {
            if (WindowView.of(layout.windows().get(index), frame).bounds().contains(x, y)) return index;
        }
        return -1;
    }

    /** Smaller windows are always in front, so none can disappear behind another one. */
    private List<Integer> backToFront() {
        List<WindowState> windows = layout.windows();
        return IntStream.range(0, windows.size()).boxed()
                .sorted(Comparator.comparingInt((Integer index) ->
                        WindowView.of(windows.get(index), frame).bounds().area()).reversed())
                .toList();
    }

    private TabBar bar(WindowState window, WindowView view) {
        List<TabBar.Label> labels = window.tabs().stream().map(id -> new TabBar.Label(
                id, nameOf(id), views.get(id).unread(), id.equals(window.active())
        )).toList();
        return new TabBar(view.bounds(), window.locked(), labels, measurer, theme);
    }

    private void updateFilters() {
        Map<String, TabFilter> filters = new HashMap<>();
        layout.tabs().forEach(tab -> filters.put(tab.id(), new TabFilter(tab)));
        List<TabFilter> exclusive = layout.tabs().stream()
                .filter(ChatTab::exclusive)
                .map(tab -> filters.get(tab.id()))
                .toList();

        views.keySet().retainAll(filters.keySet());
        for (ChatTab tab : layout.tabs()) {
            TabFilter own = filters.get(tab.id());
            Predicate<ChatMessage> shown = message -> sources.contains(message.source()) && own.test(message)
                    && (tab.exclusive() || exclusive.stream().noneMatch(other -> other.test(message)));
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

}
