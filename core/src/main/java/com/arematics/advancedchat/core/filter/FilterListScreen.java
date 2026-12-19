package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Filters in the order they work, with a test for all of them together. Every change applies at once. */
class FilterListScreen implements UiHandler {

    private static final String NEW = "new";
    private static final String PASTE = "paste";
    private static final String EDIT = "edit:";
    private static final String UP = "up:";
    private static final String DOWN = "down:";
    private static final String ENABLED = "enabled:";
    private static final String ROW = "row:";
    private static final String LIST = "list";
    private static final String STATUS = "status";

    private final FilterScreens context;
    private final Form form;
    private final FilterTest test;
    private final Consumer<List<ChatFilter>> onChange;
    private final List<ChatFilter> filters;
    private final boolean topLevel;
    private UiView view;

    private FilterListScreen(
            FilterScreens context,
            List<ChatFilter> filters,
            boolean topLevel,
            Consumer<List<ChatFilter>> onChange
    ) {
        this.context = context;
        this.form = context.form();
        this.test = new FilterTest(context, context.sample());
        this.onChange = onChange;
        this.topLevel = topLevel;
        this.filters = new ArrayList<>(filters);
        test.run(filters);
    }

    /**
     * @param topLevel false for the sub-filters of another one
     * @param onChange gets all filters of this screen after every change
     */
    static void open(
            @NotNull FilterScreens context,
            @NotNull String title,
            @NotNull List<ChatFilter> filters,
            boolean topLevel,
            @NotNull Consumer<List<ChatFilter>> onChange
    ) {
        FilterListScreen screen = new FilterListScreen(context, filters, topLevel, onChange);
        screen.view = context.screens().open(ChatText.of(title), screen.content(), screen);
    }

    @Override
    public void onClick(@NotNull String id) {
        if (id.equals(NEW)) {
            add(ChatFilter.create(form.text("new.name"), ""));
        } else if (id.equals(PASTE)) {
            paste();
        } else if (id.startsWith(EDIT)) {
            edit(find(id.substring(EDIT.length())));
        } else if (id.startsWith(UP)) {
            move(id.substring(UP.length()), -1);
        } else if (id.startsWith(DOWN)) {
            move(id.substring(DOWN.length()), 1);
        }
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        if (id.equals(FilterTest.INPUT)) {
            test.type(value);
            test.run(filters);
            return;
        }
        if (!id.startsWith(ENABLED)) return;

        ChatFilter filter = find(id.substring(ENABLED.length()));
        replace(filter.withEnabled(Boolean.parseBoolean(value)));
    }

    private void add(ChatFilter filter) {
        filters.add(filter);
        changed();
        view.replace(LIST, list());
        edit(filter);
    }

    private void paste() {
        ChatFilter pasted;
        try {
            pasted = FilterFile.parseShared(context.actions().clipboard());
        } catch (IllegalArgumentException exception) {
            view.replace(STATUS, new UiNode.Label(ChatText.of(form.text("paste.nothing"), Form.WARNING)));
            return;
        }
        add(pasted);
    }

    private void edit(ChatFilter filter) {
        FilterEditor.open(context, filter, context.sample(), topLevel, this::replace, () -> {
            filters.remove(indexOf(filter.id()));
            changed();
            view.replace(LIST, list());
        });
    }

    private void replace(ChatFilter changed) {
        int index = indexOf(changed.id());
        filters.set(index, changed);
        changed();
        showRow(index);
    }

    private void move(String id, int by) {
        int index = indexOf(id);
        int target = index + by;
        if (target < 0 || target >= filters.size()) return;

        Collections.swap(filters, index, target);
        changed();
        showRow(index);
        showRow(target);
    }

    /** Only this row is rebuilt, so a long list stays where the player has scrolled it. */
    private void showRow(int index) {
        view.replace(ROW + index, row(filters.get(index)));
    }

    private void changed() {
        onChange.accept(List.copyOf(filters));
        test.run(filters);
        view.replace(STATUS, explanation());
    }

    private UiNode content() {
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.Button(NEW, ChatText.of(form.text(NEW)), Look.MAIN),
                        new UiNode.Button(PASTE, ChatText.of(form.text(PASTE))),
                        new UiNode.Slot(STATUS, explanation())
                )),
                new UiNode.Slot(LIST, list()),
                test.node()
        ));
    }

    private UiNode explanation() {
        return new UiNode.Label(ChatText.of(form.text("list.explanation"), Form.DESCRIPTION));
    }

    private UiNode list() {
        List<UiNode> rows = new ArrayList<>();
        for (int index = 0; index < filters.size(); index++) {
            rows.add(new UiNode.Slot(ROW + index, row(filters.get(index))));
        }
        if (rows.isEmpty()) rows.add(new UiNode.Label(ChatText.of(form.text("list.empty"), Form.DESCRIPTION)));
        return new UiNode.Group(Direction.COLUMN, true, rows);
    }

    private UiNode row(ChatFilter filter) {
        String id = filter.id();
        TextStyle nameStyle = filter.enabled() ? TextStyle.EMPTY : Form.DESCRIPTION;
        ChatText label = ChatText.of(filter.name() + "\n", nameStyle).append(summary(filter));
        return new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                new UiNode.Toggle(ENABLED + id, ChatText.EMPTY, filter.enabled()),
                new UiNode.Label(label),
                new UiNode.Button(UP + id, ChatText.of("↑"), Look.QUIET),
                new UiNode.Button(DOWN + id, ChatText.of("↓"), Look.QUIET),
                new UiNode.Button(EDIT + id, ChatText.of(form.text("edit")))
        )));
    }

    private ChatText summary(ChatFilter filter) {
        FilterProblem problem = context.filters().problem(filter.id());
        if (problem != null) return ChatText.of(form.name("problem", problem), Form.WARNING);

        FilterCondition condition = filter.condition();
        String searched = condition.match().needsText() ? condition.text() : form.name("match", condition.match());
        if (searched.isEmpty()) return ChatText.of(form.text("unfinished"), Form.WARNING);

        String found = form.text("hits", searched, context.filters().hits(filter.id()));
        String tab = topLevel ? context.tabs().tabOf(filter) : null;
        return ChatText.of(tab == null ? found : found + " · " + form.text("tab.used", tab), Form.DESCRIPTION);
    }

    private ChatFilter find(String id) {
        return filters.get(indexOf(id));
    }

    private int indexOf(String id) {
        return filters.stream().map(ChatFilter::id).toList().indexOf(id);
    }

}
