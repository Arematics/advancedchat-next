package com.arematics.advancedchat.core.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.Filters;
import com.arematics.advancedchat.core.filter.Replacement;
import com.arematics.advancedchat.core.ui.Form;
import com.arematics.advancedchat.core.ui.MessagePreview;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Edits one tab and the window it is in. Shows at once which messages the tab would get, changes apply on closing. */
public class TabEditor implements UiHandler {

    private static final String PREFIX = "advancedchat.tab";

    private static final String NAME = "name";
    private static final String MATCH = "match";
    private static final String TEXT = "text";
    private static final String START_INPUT = "start_input";
    private static final String EXCLUSIVE = "exclusive";
    private static final String SCALE = "scale";
    private static final String LOCKED = "locked";
    private static final String RESET_PLACE = "reset_place";
    private static final String DELETE = "delete";
    private static final String RESULT = "result";
    private static final String CONDITION = "condition";
    private static final String FILTER = "filter:";
    private static final String MANAGE_FILTERS = "manage_filters";

    private static final int MAX_NAME = 32;
    private static final int MAX_TEXT = 256;
    private static final int SCALE_STEP = 10;

    private static final int PREVIEW_LINES = 3;

    private final ChatLayout chat;
    private final MessageHistory history;
    private final Filters filters;
    private final Runnable openFilters;
    private final Form form;
    private final MessagePreview preview;
    private ChatTab tab;
    private WindowState window;
    private UiView view;
    private ChatText result;
    private boolean deleted;

    private TabEditor(
            ChatLayout chat,
            MessageHistory history,
            Filters filters,
            Runnable openFilters,
            Translator translator,
            TextMeasurer measurer,
            ChatTab tab
    ) {
        this.chat = chat;
        this.history = history;
        this.filters = filters;
        this.openFilters = openFilters;
        this.form = new Form(PREFIX, translator);
        this.preview = new MessagePreview(measurer, PREVIEW_LINES);
        this.tab = tab;
        this.window = chat.layout().windows().get(chat.layout().windowOf(tab.id()));
        search();
    }

    /**
     * @param openFilters opens the list of filters on top
     * @return to be called when the filters have changed
     */
    public static @NotNull Runnable open(
            @NotNull UiScreens screens,
            @NotNull ChatLayout chat,
            @NotNull MessageHistory history,
            @NotNull Filters filters,
            @NotNull Runnable openFilters,
            @NotNull Translator translator,
            @NotNull TextMeasurer measurer,
            @NotNull String tab
    ) {
        ChatTab edited = Objects.requireNonNull(chat.layout().tab(tab));
        TabEditor editor = new TabEditor(chat, history, filters, openFilters, translator, measurer, edited);
        editor.view = screens.open(ChatText.of(editor.form.text("title")), editor.content(), editor);
        return editor::showFilters;
    }

    public static @NotNull String nameOf(@NotNull ChatTab tab, @NotNull Translator translator) {
        return tab.name().isBlank() ? new Form(PREFIX, translator).name(MATCH, tab.match()) : tab.name();
    }

    @Override
    public void onClick(@NotNull String id) {
        switch (id) {
            case DELETE -> {
                deleted = true;
                view.close();
            }
            case MANAGE_FILTERS -> openFilters.run();
            case RESET_PLACE -> {
                window = window.withPlacement(null);
                view.close();
            }
            default -> {
            }
        }
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        if (id.startsWith(FILTER)) {
            chooseFilter(id.substring(FILTER.length()), Boolean.parseBoolean(value));
            return;
        }
        switch (id) {
            case NAME -> tab = tab.withName(value);
            case START_INPUT -> tab = tab.withStartInput(value);
            case EXCLUSIVE -> tab = tab.withExclusive(Boolean.parseBoolean(value));
            case SCALE -> window = window.withScale(Integer.parseInt(value));
            case LOCKED -> window = window.withLocked(Boolean.parseBoolean(value));
            case TEXT -> {
                tab = tab.withText(value);
                showResult();
            }
            case MATCH -> {
                tab = tab.withMatch(form.chosen(MATCH, TabMatch.class, value));
                view.replace(CONDITION, condition());
                showResult();
            }
            default -> {
            }
        }
    }

    @Override
    public void onClose() {
        Layout layout = chat.layout();
        if (layout.tab(tab.id()) == null) return;

        Layout changed = layout.update(tab).update(layout.windowOf(tab.id()), window);
        chat.setLayout(deleted ? changed.remove(tab.id()) : changed);
    }

    private void chooseFilter(String filter, boolean chosen) {
        // Filters that were deleted leave the tab here
        tab = tab.withFilters(filters.all().stream()
                .map(ChatFilter::id)
                .filter(id -> id.equals(filter) ? chosen : tab.filters().contains(id))
                .toList());
        showResult();
    }

    private void showFilters() {
        if (tab.match() != TabMatch.FILTER) return;

        view.replace(CONDITION, condition());
        showResult();
    }

    private void showResult() {
        search();
        view.replace(RESULT, new UiNode.Label(result));
    }

    private void search() {
        TabFilter filter = new TabFilter(tab, filters::finds);
        List<ChatMessage> messages = history.messages();
        List<ChatMessage> matching = messages.stream().filter(filter).toList();
        String problem = filter.isValid() ? filterProblem() : form.text("invalid");
        result = problem == null
                ? ChatText.of(form.text("result", matching.size(), messages.size()), Form.DESCRIPTION)
                : ChatText.of(problem, Form.WARNING);
        preview.show(matching);
    }

    /** @return why the tab stays empty although it looks right, or null */
    private @Nullable String filterProblem() {
        if (tab.match() != TabMatch.FILTER) return null;

        List<ChatFilter> chosen = filters.all().stream()
                .filter(filter -> tab.filters().contains(filter.id()))
                .toList();
        if (chosen.isEmpty()) return form.text("filter.none");
        for (ChatFilter filter : chosen) {
            if (!filter.enabled()) return form.text("filter.off", filter.name());
            if (filter.action().replacement() == Replacement.HIDE) return form.text("filter.hides", filter.name());
        }
        return null;
    }

    private UiNode content() {
        boolean canDelete = chat.layout().tabs().size() > 1;
        UiNode reset = new UiNode.Button(RESET_PLACE, ChatText.of(form.text(RESET_PLACE)));
        UiNode delete = new UiNode.Button(DELETE, ChatText.of(form.text(DELETE)), Look.DANGER);
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.COLUMN, true, List.of(
                        form.row(NAME, new UiNode.TextInput(NAME, tab.name(), MAX_NAME, form.text(NAME))),
                        form.choice(MATCH, tab.match()),
                        new UiNode.Slot(CONDITION, condition()),
                        form.row(START_INPUT, new UiNode.TextInput(START_INPUT, tab.startInput(), MAX_TEXT, "/msg Alex ")),
                        form.toggle(EXCLUSIVE, tab.exclusive()),
                        form.row(SCALE, new UiNode.Slider(
                                SCALE, WindowState.MIN_SCALE, WindowState.MAX_SCALE, SCALE_STEP, window.scale()
                        )),
                        form.toggle(LOCKED, window.locked()),
                        new UiNode.Group(Direction.ROW, false, canDelete ? List.of(reset, delete) : List.of(reset))
                )),
                new UiNode.Slot(RESULT, new UiNode.Label(result)),
                preview.node()
        ));
    }

    private UiNode condition() {
        if (tab.match() == TabMatch.FILTER) return filterChoice();
        if (!tab.match().needsText()) return Form.NOTHING;
        return form.row(TEXT, new UiNode.TextInput(TEXT, tab.text(), MAX_TEXT, form.text(TEXT), true));
    }

    private UiNode filterChoice() {
        List<UiNode> rows = new ArrayList<>();
        for (ChatFilter filter : filters.all()) {
            String id = filter.id();
            String searched = filter.condition().text();
            ChatText label = ChatText.of(filter.name() + (searched.isEmpty() ? "" : "\n"))
                    .append(ChatText.of(searched, Form.DESCRIPTION));
            rows.add(new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                    new UiNode.Label(label),
                    new UiNode.Toggle(FILTER + id, ChatText.EMPTY, tab.filters().contains(id))
            ))));
        }
        String button = form.text(rows.isEmpty() ? "filter.create" : "filter.manage");
        rows.add(new UiNode.Button(MANAGE_FILTERS, ChatText.of(button)));
        return new UiNode.Group(Direction.COLUMN, false, rows);
    }

}
