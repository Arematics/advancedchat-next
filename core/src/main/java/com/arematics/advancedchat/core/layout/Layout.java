package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * All tabs and the windows they are in. Always complete: there is at least one tab, every tab is in exactly one window and
 * no window is empty. Every change returns a new layout.
 */
public record Layout(@NotNull List<ChatTab> tabs, @NotNull List<WindowState> windows) {

    public Layout {
        if (tabs.isEmpty()) throw new IllegalArgumentException("At least one tab is needed");
        tabs = uniqueTabs(tabs);
        windows = pinnedFirst(tabs, completeWindows(tabs, windows));
    }

    public static @NotNull Layout of(@NotNull ChatTab tab) {
        return new Layout(List.of(tab), List.of());
    }

    public @Nullable ChatTab tab(@NotNull String id) {
        return tabs.stream().filter(tab -> tab.id().equals(id)).findFirst().orElse(null);
    }

    /** @return index of the window a tab is in */
    public int windowOf(@NotNull String tab) {
        for (int index = 0; index < windows.size(); index++) {
            if (windows.get(index).tabs().contains(tab)) return index;
        }
        throw new IllegalArgumentException("Unknown tab: " + tab);
    }

    /** Adds the tab to the end of the window and shows it. */
    public @NotNull Layout add(@NotNull ChatTab tab, int window) {
        List<ChatTab> extended = new ArrayList<>(tabs);
        extended.add(tab);
        WindowState state = windows.get(window);
        List<String> ids = new ArrayList<>(state.tabs());
        ids.add(tab.id());
        return new Layout(extended, replaced(window, state.withTabs(ids).withActive(tab.id())));
    }

    public @NotNull Layout update(@NotNull ChatTab tab) {
        return new Layout(tabs.stream().map(old -> old.id().equals(tab.id()) ? tab : old).toList(), windows);
    }

    /** The last tab stays. */
    public @NotNull Layout remove(@NotNull String tab) {
        if (tabs.size() == 1) return this;
        return new Layout(tabs.stream().filter(old -> !old.id().equals(tab)).toList(), windows);
    }

    public @NotNull Layout activate(@NotNull String tab) {
        int window = windowOf(tab);
        return update(window, windows.get(window).withActive(tab));
    }

    public @NotNull Layout update(int window, @NotNull WindowState state) {
        return new Layout(tabs, replaced(window, state));
    }

    /** Moves a tab within its window or into another one and shows it there. */
    public @NotNull Layout move(@NotNull String tab, int window, int position) {
        List<WindowState> changed = without(tab);
        WindowState target = changed.get(window);
        List<String> ids = new ArrayList<>(target.tabs());
        ids.add(Math.clamp(position, 0, ids.size()), tab);
        changed.set(window, target.withTabs(ids).withActive(tab));
        return new Layout(tabs, changed);
    }

    /** Gives a tab its own window. A window with only this tab just moves. */
    public @NotNull Layout detach(@NotNull String tab, @NotNull Placement placement) {
        int window = windowOf(tab);
        WindowState source = windows.get(window);
        if (source.tabs().size() == 1) return update(window, source.withPlacement(placement));

        List<WindowState> changed = without(tab);
        changed.add(WindowState.of(tab, placement));
        return new Layout(tabs, changed);
    }

    private List<WindowState> without(String tab) {
        List<WindowState> changed = new ArrayList<>(windows);
        changed.replaceAll(window -> window.withTabs(
                window.tabs().stream().filter(id -> !id.equals(tab)).toList()
        ));
        return changed;
    }

    private List<WindowState> replaced(int window, WindowState state) {
        List<WindowState> changed = new ArrayList<>(windows);
        changed.set(window, state);
        return changed;
    }

    private static List<ChatTab> uniqueTabs(List<ChatTab> tabs) {
        Set<String> ids = new HashSet<>();
        return tabs.stream().filter(tab -> ids.add(tab.id())).toList();
    }

    private static List<WindowState> pinnedFirst(List<ChatTab> tabs, List<WindowState> windows) {
        List<String> pinned = tabs.stream().filter(ChatTab::pinned).map(ChatTab::id).toList();
        return windows.stream().map(window -> window.withTabs(
                window.tabs().stream().sorted(Comparator.comparing(id -> !pinned.contains(id))).toList()
        )).toList();
    }

    /** The file can be edited by hand, so nothing about it is taken for granted. */
    private static List<WindowState> completeWindows(List<ChatTab> tabs, List<WindowState> windows) {
        Set<String> missing = new HashSet<>();
        tabs.forEach(tab -> missing.add(tab.id()));

        List<WindowState> complete = new ArrayList<>();
        for (WindowState window : windows) {
            WindowState cleaned = window.withTabs(window.tabs().stream().filter(missing::remove).toList());
            if (!cleaned.tabs().isEmpty()) complete.add(cleaned);
        }
        if (missing.isEmpty()) return List.copyOf(complete);

        List<String> homeless = tabs.stream().map(ChatTab::id).filter(missing::contains).toList();
        if (complete.isEmpty()) {
            complete.add(new WindowState(homeless, homeless.getFirst(), null, false));
            return List.copyOf(complete);
        }
        List<String> ids = new ArrayList<>(complete.getFirst().tabs());
        ids.addAll(homeless);
        complete.set(0, complete.getFirst().withTabs(ids));
        return List.copyOf(complete);
    }

}
