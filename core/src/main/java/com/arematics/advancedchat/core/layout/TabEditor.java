package com.arematics.advancedchat.core.layout;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.MessageHistory;
import org.jetbrains.annotations.NotNull;

/** Edits one tab and the window it is in. Shows at once which messages the tab would get, changes apply on closing. */
public class TabEditor implements UiHandler {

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

    private static final int MAX_NAME = 32;
    private static final int MAX_TEXT = 256;
    private static final int SCALE_STEP = 10;

    private static final int PREVIEW_LINES = 3;
    private static final int LINE_HEIGHT = 9;
    private static final int TEXT_OFFSET = 8;
    private static final int PREVIEW_INDENT = 4;
    private static final int PREVIEW_MARGINS = 12;

    private static final TextStyle DESCRIPTION = TextStyle.EMPTY.withColor(0xAAAAAA);
    private static final TextStyle WARNING = TextStyle.EMPTY.withColor(0xFF5555);

    private final ChatLayout chat;
    private final MessageHistory history;
    private final Translator translator;
    private final TextMeasurer measurer;
    private ChatTab tab;
    private WindowState window;
    private UiView view;
    private ChatWindow preview;
    private ChatText result;
    private boolean deleted;

    private TabEditor(
            ChatLayout chat,
            MessageHistory history,
            Translator translator,
            TextMeasurer measurer,
            ChatTab tab
    ) {
        this.chat = chat;
        this.history = history;
        this.translator = translator;
        this.measurer = measurer;
        this.tab = tab;
        this.window = chat.layout().windows().get(chat.layout().windowOf(tab.id()));
        search();
    }

    public static void open(
            @NotNull UiScreens screens,
            @NotNull ChatLayout chat,
            @NotNull MessageHistory history,
            @NotNull Translator translator,
            @NotNull TextMeasurer measurer,
            @NotNull String tab
    ) {
        ChatTab edited = Objects.requireNonNull(chat.layout().tab(tab));
        TabEditor editor = new TabEditor(chat, history, translator, measurer, edited);
        editor.view = screens.open(ChatText.of(editor.text("title")), editor.content(), editor);
    }

    public static @NotNull String nameOf(@NotNull ChatTab tab, @NotNull Translator translator) {
        return tab.name().isBlank() ? nameOf(tab.match(), translator) : tab.name();
    }

    @Override
    public void onClick(@NotNull String id) {
        switch (id) {
            case DELETE -> {
                deleted = true;
                view.close();
            }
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
                tab = tab.withMatch(match(value));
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

    private void showResult() {
        search();
        view.replace(RESULT, new UiNode.Label(result));
    }

    private void search() {
        TabFilter filter = new TabFilter(tab);
        List<ChatMessage> messages = history.messages();
        List<ChatMessage> matching = messages.stream().filter(filter).toList();
        result = filter.isValid()
                ? ChatText.of(text("result", matching.size(), messages.size()), DESCRIPTION)
                : ChatText.of(text("invalid"), WARNING);

        MessageHistory newest = new MessageHistory(PREVIEW_LINES, 0);
        newest.restore(matching.subList(Math.max(0, matching.size() - PREVIEW_LINES), matching.size()));
        preview = new ChatWindow(newest, measurer, Instant::now, ChatStyle.DEFAULT);
    }

    private UiNode content() {
        boolean canDelete = chat.layout().tabs().size() > 1;
        UiNode reset = new UiNode.Button(RESET_PLACE, ChatText.of(text(RESET_PLACE)));
        UiNode delete = new UiNode.Button(DELETE, ChatText.of(text(DELETE), WARNING));
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.COLUMN, true, List.of(
                        row(NAME, new UiNode.TextInput(NAME, tab.name(), MAX_NAME, text(NAME))),
                        row(MATCH, new UiNode.Choice(MATCH, matchNames(), matchName(tab.match()))),
                        new UiNode.Slot(CONDITION, condition()),
                        row(START_INPUT, new UiNode.TextInput(START_INPUT, tab.startInput(), MAX_TEXT, "/msg Alex ")),
                        row(EXCLUSIVE, new UiNode.Toggle(EXCLUSIVE, ChatText.EMPTY, tab.exclusive())),
                        row(SCALE, new UiNode.Slider(
                                SCALE, WindowState.MIN_SCALE, WindowState.MAX_SCALE, SCALE_STEP, window.scale()
                        )),
                        row(LOCKED, new UiNode.Toggle(LOCKED, ChatText.EMPTY, window.locked())),
                        new UiNode.Group(Direction.ROW, false, canDelete ? List.of(reset, delete) : List.of(reset))
                )),
                new UiNode.Slot(RESULT, new UiNode.Label(result)),
                new UiNode.Drawing(PREVIEW_LINES * LINE_HEIGHT, this::drawPreview)
        ));
    }

    private UiNode condition() {
        if (!tab.match().needsText()) return new UiNode.Label(ChatText.EMPTY);
        return row(TEXT, new UiNode.TextInput(TEXT, tab.text(), MAX_TEXT, text(TEXT)));
    }

    private UiNode row(String key, UiNode control) {
        ChatText label = ChatText.of(text(key) + "\n").append(ChatText.of(text(key + ".description"), DESCRIPTION));
        return new UiNode.Group(Direction.ROW, false, List.of(new UiNode.Label(label), control));
    }

    private void drawPreview(Canvas canvas, int width, int height) {
        ChatArea area = new ChatArea(
                width - PREVIEW_MARGINS, height, PREVIEW_LINES, LINE_HEIGHT, TEXT_OFFSET, 1, 0.5f, true
        );
        canvas.layer(PREVIEW_INDENT, 0, 1, false, layer -> preview.draw(layer, area));
    }

    private List<String> matchNames() {
        return Arrays.stream(TabMatch.values()).map(this::matchName).toList();
    }

    private String matchName(TabMatch match) {
        return nameOf(match, translator);
    }

    private static String nameOf(TabMatch match, Translator translator) {
        return translator.translate("advancedchat.tab.match." + match.name().toLowerCase(Locale.ROOT));
    }

    private TabMatch match(String name) {
        return Arrays.stream(TabMatch.values())
                .filter(match -> matchName(match).equals(name))
                .findFirst().orElseThrow();
    }

    private String text(String key, Object... arguments) {
        return translator.translate("advancedchat.tab." + key, arguments);
    }

}
