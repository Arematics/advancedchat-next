package com.arematics.advancedchat.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.ui.PanelPlace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The whole screen: one element, and maybe a menu above it. Hands out everything the player does. */
public class Root extends Container {

    private final UiPlatform platform;
    private final PanelPlace place;
    private final List<Runnable> tasks = new ArrayList<>();
    private @Nullable Element content;
    private @Nullable Element menu;
    private int menuX;
    private int menuY;
    private int screenWidth;
    private int screenHeight;
    private boolean isDirty = true;
    private @Nullable Element pointed;
    private @Nullable Element focused;
    private boolean focusedByKeyboard;

    /** @param place where the content is, asked again after each change of its size */
    public Root(@NotNull UiPlatform platform, @NotNull PanelPlace place) {
        super(Length.fill(100), Length.fill(100));
        this.platform = platform;
        this.place = place;
    }

    public void setContent(@NotNull Element content) {
        this.content = content;
        adopt(content);
    }

    public void setScreen(int width, int height) {
        screenWidth = width;
        screenHeight = height;
        needsLayout();
    }

    /** Runs a task when nobody goes through the elements. Everything that adds or removes some has to wait for that. */
    public void queue(@NotNull Runnable task) {
        tasks.add(task);
    }

    /** Opens a menu that disappears as soon as the player clicks beside it. */
    public void openMenu(@NotNull Element menu, int x, int y) {
        closeMenu();
        this.menu = menu;
        menuX = x;
        menuY = y;
        adopt(menu);
    }

    public void closeMenu() {
        if (menu == null) return;

        abandon(menu);
        menu = null;
    }

    public @Nullable Element menu() {
        return menu;
    }

    void needsLayout() {
        isDirty = true;
    }

    /** Runs what is waiting and gives everything its place. */
    public void settle() {
        while (!tasks.isEmpty()) {
            List<Runnable> waiting = List.copyOf(tasks);
            tasks.clear();
            waiting.forEach(Runnable::run);
        }
        if (focused != null && focused.findRoot() != this) focus(null, false);
        if (!isDirty) return;

        isDirty = false;
        resize(screenWidth, screenHeight);
        moveTo(0, 0);
    }

    public void drawFrame(@NotNull Canvas canvas, int mouseX, int mouseY, float ticks) {
        settle();
        Frame frame = new Frame(canvas, mouseX, mouseY, ticks, new Frame.Clip(0, 0, screenWidth, screenHeight));
        pointed = at(mouseX, mouseY);
        update(frame);
        draw(frame);

        Element hinted = pointed;
        while (hinted != null && !hinted.showHint(frame)) hinted = hinted.parent();
    }

    @Override
    public @NotNull List<Element> children() {
        if (content == null) return List.of();
        return menu == null ? List.of(content) : List.of(content, menu);
    }

    @Override
    protected void measureChildren(int spaceWidth, int spaceHeight) {
        children().forEach(child -> child.resize(spaceWidth, spaceHeight));
    }

    @Override
    protected void placeChildren() {
        if (content != null) {
            PanelPlace.Position found = place.find(width(), height(), content.width(), content.height());
            content.moveTo(found.x(), found.y());
        }
        if (menu != null) {
            menu.moveTo(Math.min(menuX, width() - menu.width()), Math.min(menuY, height() - menu.height()));
        }
    }

    public boolean pressed(@NotNull Press press) {
        settle();
        if (menu != null && !menu.contains(press.x(), press.y())) closeMenu();
        Element clicked = at(press.x(), press.y());
        focus(clicked != null && clicked.canFocus() ? clicked : null, false);
        if (menu != null && menu.contains(press.x(), press.y())) {
            menu.press(press);
            return true;
        }
        return press(press);
    }

    public void dragged(@NotNull Press press, double x, double y) {
        settle();
        if (focused != null) focused.drag(press, x, y);
    }

    public void released(@NotNull Press press) {
        if (focused != null) focused.release(press);
    }

    public boolean scrolled(double x, double y, double amount) {
        settle();
        return scroll(x, y, amount);
    }

    public boolean keyPressed(@NotNull KeyPress press) {
        settle();
        if (focused != null && focused.takesKeysFirst() && !press.control() && focused.key(press)) return true;
        if (press.key() == KeyPress.Key.TAB) {
            focusNext(!press.shift());
            return true;
        }
        if (press.alt() && press.key().isArrow()) {
            focusTowards(press.key());
            return true;
        }
        return focused != null && focused.key(press);
    }

    public boolean typed(@NotNull NativeHandle character) {
        settle();
        return focused != null && focused.type(character);
    }

    public @NotNull Cursor currentCursor() {
        return pointed == null ? Cursor.ARROW : pointed.cursor();
    }

    private void focusNext(boolean forwards) {
        List<Element> all = focusable();
        if (all.isEmpty()) return;

        int index = all.indexOf(focused);
        int next = index < 0 ? forwards ? 0 : all.size() - 1 : index + (forwards ? 1 : -1);
        focus(all.get(Math.floorMod(next, all.size())), true);
    }

    private void focusTowards(KeyPress.Key direction) {
        Element from = focused;
        if (from == null) return;

        focusable().stream()
                .filter(element -> element != from && wayTo(element, from, direction) >= 0)
                .min(Comparator.comparingInt(element ->
                        wayTo(element, from, direction) + 2 * besides(element, from, direction)))
                .ifPresent(element -> focus(element, true));
    }

    private int wayTo(Element element, Element from, KeyPress.Key direction) {
        return switch (direction) {
            case LEFT -> from.x() - element.right();
            case RIGHT -> element.x() - from.right();
            case UP -> from.y() - element.bottom();
            default -> element.y() - from.bottom();
        };
    }

    private int besides(Element element, Element from, KeyPress.Key direction) {
        boolean sideways = direction == KeyPress.Key.LEFT || direction == KeyPress.Key.RIGHT;
        return Math.abs(sideways ? element.y() - from.y() : element.x() - from.x());
    }

    private List<Element> focusable() {
        List<Element> found = new ArrayList<>();
        visit(element -> {
            if (element.canFocus()) found.add(element);
        });
        return found;
    }

    private void focus(@Nullable Element element, boolean byKeyboard) {
        focusedByKeyboard = byKeyboard;
        if (element == focused) return;

        Element before = focused;
        focused = element;
        if (before != null) before.focusChanged(false);
        if (element != null) element.focusChanged(true);
    }

    /** The game takes the keyboard away while another screen is shown. The focused element gets it back afterwards. */
    public void setActive(boolean active) {
        if (focused != null) focused.focusChanged(active);
    }

    @Nullable Element pointed() {
        return pointed;
    }

    public @Nullable Element focused() {
        return focused;
    }

    /** @return whether the keyboard belongs to a text input at the moment */
    public boolean isTyping() {
        return focused != null && focused.takesKeysFirst();
    }

    @Nullable Element markedFocus() {
        return focusedByKeyboard && focused != null && !focused.takesKeysFirst() ? focused : null;
    }

    @NotNull UiPlatform platform() {
        return platform;
    }

    @Override
    @NotNull Root findRoot() {
        return this;
    }

}
