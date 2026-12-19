package com.arematics.advancedchat.core.input;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Edits all shortcodes. Every change applies at once, rows with a mistake are left out until they are correct. */
public class ShortcodeScreen implements UiHandler {

    private static final String NEW = "new";
    private static final String DEFAULTS = "defaults";
    private static final String LIST = "list";
    private static final String NAME = "name:";
    private static final String TEXT = "text:";
    private static final String DELETE = "delete:";
    private static final String STATUS = "status:";

    private final Form form;
    private final Consumer<List<Shortcode>> onChange;
    private final Map<Integer, Row> rows = new LinkedHashMap<>();
    private int nextRow;
    private UiView view;

    private ShortcodeScreen(
            Translator translator,
            List<Shortcode> codes,
            Consumer<List<Shortcode>> onChange
    ) {
        this.form = new Form("advancedchat.shortcode", translator);
        this.onChange = onChange;
        codes.forEach(code -> add(new Row(code.name(), code.text())));
    }

    /** @param onChange gets all correct shortcodes after every change */
    public static void open(
            @NotNull UiScreens screens,
            @NotNull Translator translator,
            @NotNull List<Shortcode> codes,
            @NotNull Consumer<List<Shortcode>> onChange
    ) {
        ShortcodeScreen screen = new ShortcodeScreen(translator, codes, onChange);
        screen.view = screens.open(ChatText.of(screen.form.text("title")), screen.content(), screen);
    }

    @Override
    public void onClick(@NotNull String id) {
        if (id.equals(NEW)) {
            addFirst();
        } else if (id.equals(DEFAULTS)) {
            addDefaults();
        } else if (id.startsWith(DELETE)) {
            rows.remove(number(id, DELETE));
        } else {
            return;
        }
        view.replace(LIST, list());
        changed();
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        if (id.startsWith(NAME)) {
            rows.computeIfPresent(number(id, NAME), (number, row) -> new Row(value, row.text));
        } else if (id.startsWith(TEXT)) {
            rows.computeIfPresent(number(id, TEXT), (number, row) -> new Row(row.name, value));
        }
        changed();
        // A name can become free or taken by a change in another row
        Set<String> names = new HashSet<>();
        rows.forEach((number, row) -> view.replace(STATUS + number, status(row, names)));
    }

    /** Seen at once, the list starts at the top again anyway. */
    private void addFirst() {
        Map<Integer, Row> others = new LinkedHashMap<>(rows);
        rows.clear();
        add(new Row("", ""));
        rows.putAll(others);
    }

    private void addDefaults() {
        Set<String> names = new HashSet<>(rows.values().stream().map(Row::name).toList());
        Shortcode.DEFAULTS.stream()
                .filter(code -> !names.contains(code.name()))
                .forEach(code -> add(new Row(code.name(), code.text())));
    }

    private void add(Row row) {
        rows.put(nextRow++, row);
    }

    private void changed() {
        Set<String> names = new HashSet<>();
        onChange.accept(rows.values().stream()
                .filter(row -> row.mistake(names) == null)
                .map(row -> new Shortcode(row.name, row.text))
                .toList());
    }

    private UiNode content() {
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.Button(NEW, ChatText.of(form.text(NEW)), Look.MAIN),
                        new UiNode.Button(DEFAULTS, ChatText.of(form.text(DEFAULTS))),
                        new UiNode.Label(ChatText.of(form.text("explanation"), Form.DESCRIPTION))
                )),
                new UiNode.Slot(LIST, list())
        ));
    }

    private UiNode list() {
        Set<String> names = new HashSet<>();
        List<UiNode> nodes = new ArrayList<>();
        rows.forEach((number, row) -> nodes.add(new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                new UiNode.Slot(STATUS + number, status(row, names)),
                new UiNode.TextInput(NAME + number, row.name, Shortcode.MAX_NAME_LENGTH, form.text("name")),
                new UiNode.TextInput(TEXT + number, row.text, Shortcode.MAX_TEXT_LENGTH, form.text("text")),
                new UiNode.Button(DELETE + number, ChatText.of("×"), Look.DANGER)
        )))));
        return new UiNode.Group(Direction.COLUMN, true, nodes);
    }

    private UiNode status(Row row, Set<String> names) {
        String mistake = row.mistake(names);
        return new UiNode.Label(mistake == null
                ? ChatText.of(":" + row.name + ":", Form.DESCRIPTION)
                : ChatText.of(form.text(mistake), Form.WARNING));
    }

    private static int number(String id, String prefix) {
        return Integer.parseInt(id.substring(prefix.length()));
    }

    private record Row(String name, String text) {

        /** @param names of the rows before, gets the name of this one */
        private String mistake(Set<String> names) {
            if (name.isEmpty() || text.isBlank()) return "unfinished";
            if (!Shortcode.isName(name)) return "invalid";
            return names.add(name) ? null : "taken";
        }

    }

}
