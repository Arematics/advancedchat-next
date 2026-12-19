package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Edits one filter. Shows at once what it finds and what it makes of a message, changes apply on closing. */
class FilterEditor implements UiHandler {

    private static final String NAME = "name";
    private static final String MATCH = "match";
    private static final String TEXT = "text";
    private static final String EXACT_CASE = "exact_case";
    private static final String SOURCE = "source";
    private static final String SENDER = "sender";
    private static final String SERVER = "server";
    private static final String REPLACEMENT = "replacement";
    private static final String NEW_TEXT = "new_text";
    private static final String COLORED = "colored";
    private static final String COLOR = "color";
    private static final String COLOR_MESSAGE = "color_message";
    private static final String HIGHLIGHTED = "highlighted";
    private static final String BACKGROUND = "background";
    private static final String NOTICE = "notice";
    private static final String SOUND = "sound";
    private static final String NARRATE = "narrate";
    private static final String CHILDREN = "children";
    private static final String TAB = "tab";
    private static final String SHARE = "share";
    private static final String DELETE = "delete";

    private static final String CONDITION_SLOT = "condition_slot";
    private static final String REPLACEMENT_SLOT = "replacement_slot";
    private static final String COLOR_SLOT = "color_slot";
    private static final String BACKGROUND_SLOT = "background_slot";
    private static final String CHILDREN_SLOT = "children_slot";
    private static final String TAB_SLOT = "tab_slot";
    private static final String RESULT_SLOT = "result_slot";

    private static final int MAX_NAME = 32;
    private static final int MAX_TEXT = 256;
    private static final int DEFAULT_COLOR = 0xFFAA00;
    private static final int DEFAULT_BACKGROUND = 0x553300;
    private static final List<String> SOUNDS = List.of(
            "block.note_block.bell",
            "block.note_block.pling",
            "block.amethyst_block.chime",
            "entity.experience_orb.pickup",
            "entity.player.levelup",
            "entity.villager.yes"
    );

    private final SettingType.Color colors = new SettingType.Color();
    private final FilterScreens context;
    private final Form form;
    private final FilterTest test;
    private final Consumer<ChatFilter> onSave;
    private final Runnable onDelete;
    private final String id;
    private final boolean topLevel;
    private final boolean enabled;
    private UiView view;
    private boolean deleted;

    private String name;
    private FilterMatch match;
    private String text;
    private boolean exactCase;
    private FilterSource source;
    private String sender;
    private String server;
    private Replacement replacement;
    private String newText;
    private boolean colored;
    private int color;
    private boolean colorMessage;
    private boolean highlighted;
    private int background;
    private Notice notice;
    private String sound;
    private boolean narrate;
    private List<ChatFilter> children;

    private FilterEditor(
            FilterScreens context,
            ChatFilter filter,
            ChatMessage sample,
            boolean topLevel,
            Consumer<ChatFilter> onSave,
            Runnable onDelete
    ) {
        this.context = context;
        this.form = context.form();
        this.test = new FilterTest(context, sample);
        this.topLevel = topLevel;
        this.onSave = onSave;
        this.onDelete = onDelete;
        this.id = filter.id();
        this.enabled = filter.enabled();
        read(filter);
        test.run(tested());
    }

    /**
     * @param sample   message to try the filter on
     * @param topLevel false for a sub-filter, only the others can have a tab
     * @param onSave   may be called several times, since opening the sub-filters or a new tab saves as well
     */
    static void open(
            @NotNull FilterScreens context,
            @NotNull ChatFilter filter,
            @NotNull ChatMessage sample,
            boolean topLevel,
            @NotNull Consumer<ChatFilter> onSave,
            @NotNull Runnable onDelete
    ) {
        FilterEditor editor = new FilterEditor(context, filter, sample, topLevel, onSave, onDelete);
        editor.view = context.screens().open(ChatText.of(editor.form.text("title")), editor.content(), editor);
    }

    @Override
    public void onClick(@NotNull String clicked) {
        switch (clicked) {
            case CHILDREN -> FilterListScreen.open(
                    context, form.text("children.title", name), children, false, this::setChildren
            );
            case TAB -> {
                // The tab looks the filter up, so it has to exist
                onSave.accept(filter());
                context.tabs().create(filter(), tabName());
                view.replace(TAB_SLOT, tab());
            }
            case SHARE -> {
                context.actions().copyToClipboard(FilterFile.share(filter()));
                view.replace(RESULT_SLOT, new UiNode.Label(ChatText.of(form.text("shared"), Form.DESCRIPTION)));
            }
            case DELETE -> {
                deleted = true;
                view.close();
            }
            default -> {
            }
        }
    }

    @Override
    public void onChange(@NotNull String changed, @NotNull String value) {
        boolean on = Boolean.parseBoolean(value);
        switch (changed) {
            case FilterTest.INPUT -> test.type(value);
            case NAME -> name = value;
            case TEXT -> text = value;
            case EXACT_CASE -> exactCase = on;
            case SOURCE -> source = form.chosen(SOURCE, FilterSource.class, value);
            case SENDER -> sender = value;
            case SERVER -> server = value;
            case NEW_TEXT -> newText = value;
            case COLOR -> color = colors.parse(value);
            case COLOR_MESSAGE -> colorMessage = on;
            case BACKGROUND -> background = colors.parse(value);
            case NOTICE -> notice = form.chosen(NOTICE, Notice.class, value);
            case NARRATE -> narrate = on;
            case SOUND -> chooseSound(value);
            case MATCH -> {
                match = form.chosen(MATCH, FilterMatch.class, value);
                view.replace(CONDITION_SLOT, condition());
            }
            case REPLACEMENT -> {
                replacement = form.chosen(REPLACEMENT, Replacement.class, value);
                view.replace(REPLACEMENT_SLOT, replacementText());
                view.replace(TAB_SLOT, tab());
            }
            case COLORED -> {
                colored = on;
                view.replace(COLOR_SLOT, colorOptions());
            }
            case HIGHLIGHTED -> {
                highlighted = on;
                view.replace(BACKGROUND_SLOT, backgroundOptions());
            }
            default -> {
                return;
            }
        }
        test.run(tested());
        view.replace(RESULT_SLOT, result());
    }

    @Override
    public void onClose() {
        if (deleted) {
            onDelete.run();
        } else {
            onSave.accept(filter());
        }
    }

    private void setChildren(List<ChatFilter> changed) {
        children = changed;
        onSave.accept(filter());
        test.run(tested());
        view.replace(CHILDREN_SLOT, childrenButton());
    }

    private void chooseSound(String chosen) {
        sound = sounds().stream().filter(candidate -> soundName(candidate).equals(chosen)).findFirst().orElseThrow();
        if (!sound.isEmpty()) context.notifier().playSound(sound);
    }

    private void read(ChatFilter filter) {
        name = filter.name();
        children = filter.children();

        FilterCondition condition = filter.condition();
        match = condition.match();
        text = condition.text();
        exactCase = condition.exactCase();
        source = condition.source();
        sender = condition.sender();
        server = condition.server();

        FilterAction action = filter.action();
        replacement = action.replacement();
        newText = action.text();
        colored = action.color() != null;
        color = colored ? action.color() : DEFAULT_COLOR;
        colorMessage = action.colorMessage();
        highlighted = action.background() != null;
        background = highlighted ? action.background() : DEFAULT_BACKGROUND;
        notice = action.notice();
        sound = action.sound();
        narrate = action.narrate();
    }

    private ChatFilter filter() {
        return new ChatFilter(
                id, name, enabled,
                new FilterCondition(match, text, exactCase, source, sender, server),
                new FilterAction(
                        replacement, newText, colored ? color : null, colorMessage,
                        highlighted ? background : null, notice, sound, narrate
                ),
                children
        );
    }

    /** A filter that is turned off can still be tried out here. */
    private List<ChatFilter> tested() {
        return List.of(filter().withEnabled(true));
    }

    private UiNode result() {
        CompiledFilter compiled = new CompiledFilter(filter());
        List<ChatMessage> messages = context.history().messages();
        String address = context.filters().server();
        long found = messages.stream().filter(message -> compiled.matches(message, address)).count();

        FilterProblem problem = compiled.problem();
        return new UiNode.Label(problem == null
                ? ChatText.of(form.text("result", found, messages.size()), Form.DESCRIPTION)
                : ChatText.of(form.name("problem", problem), Form.WARNING));
    }

    private UiNode content() {
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.COLUMN, true, List.of(
                        input(NAME, name, MAX_NAME),
                        form.choice(MATCH, match),
                        new UiNode.Slot(CONDITION_SLOT, condition()),
                        new UiNode.Slot(TAB_SLOT, tab()),
                        form.choice(SOURCE, source),
                        input(SENDER, sender, MAX_NAME),
                        input(SERVER, server, MAX_TEXT),
                        form.choice(REPLACEMENT, replacement),
                        new UiNode.Slot(REPLACEMENT_SLOT, replacementText()),
                        form.toggle(COLORED, colored),
                        new UiNode.Slot(COLOR_SLOT, colorOptions()),
                        form.toggle(HIGHLIGHTED, highlighted),
                        new UiNode.Slot(BACKGROUND_SLOT, backgroundOptions()),
                        form.choice(NOTICE, notice),
                        form.row(SOUND, new UiNode.Choice(
                                SOUND, sounds().stream().map(this::soundName).toList(), soundName(sound)
                        )),
                        form.toggle(NARRATE, narrate),
                        new UiNode.Slot(CHILDREN_SLOT, childrenButton()),
                        new UiNode.Group(Direction.ROW, false, List.of(
                                new UiNode.Button(SHARE, ChatText.of(form.text(SHARE))),
                                new UiNode.Button(DELETE, ChatText.of(form.text(DELETE)), Look.DANGER)
                        ))
                )),
                new UiNode.Slot(RESULT_SLOT, result()),
                test.node()
        ));
    }

    private UiNode condition() {
        if (!match.needsText()) return Form.NOTHING;
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                form.row(TEXT, new UiNode.TextInput(
                        TEXT, text, Math.max(MAX_TEXT, text.length()), form.text(TEXT + ".hint"), true
                )),
                form.toggle(EXACT_CASE, exactCase)
        ));
    }

    private UiNode tab() {
        if (!topLevel) return Form.NOTHING;

        if (replacement == Replacement.HIDE) return tabHint(form.text("tab.hidden"));

        String tab = context.tabs().tabOf(filter());
        if (tab == null) return form.row(TAB, new UiNode.Button(TAB, ChatText.of(form.text("tab.create"))));
        return tabHint(form.text("tab.used", tab));
    }

    /** The default name would say nothing in a row of tabs. */
    private String tabName() {
        boolean unnamed = name.isBlank() || name.equals(form.text("new.name"));
        if (!unnamed || text.isBlank()) return name;
        String searched = Symbols.shorten(text);
        return searched.substring(0, Math.min(MAX_NAME, searched.length()));
    }

    private UiNode tabHint(String hint) {
        return new UiNode.Card(new UiNode.Label(
                ChatText.of(form.text(TAB) + "\n").append(ChatText.of(hint, Form.DESCRIPTION))
        ));
    }

    private UiNode replacementText() {
        return replacement.needsText() ? input(NEW_TEXT, newText, MAX_TEXT) : Form.NOTHING;
    }

    private UiNode colorOptions() {
        if (!colored) return Form.NOTHING;
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                form.row(COLOR, new UiNode.ColorPicker(COLOR, color)),
                form.toggle(COLOR_MESSAGE, colorMessage)
        ));
    }

    private UiNode backgroundOptions() {
        return highlighted ? form.row(BACKGROUND, new UiNode.ColorPicker(BACKGROUND, background)) : Form.NOTHING;
    }

    private UiNode childrenButton() {
        return form.row(CHILDREN, new UiNode.Button(
                CHILDREN, ChatText.of(form.text("children.edit", children.size()))
        ));
    }

    /** A shared or hand-written filter may have longer texts than the editor allows, they must not be cut. */
    private UiNode input(String key, String value, int maxLength) {
        int length = Math.max(maxLength, value.length());
        return form.row(key, new UiNode.TextInput(key, value, length, form.text(key + ".hint")));
    }

    /** @return all sounds on offer, first none, last one that was written into the file by hand */
    private List<String> sounds() {
        List<String> sounds = new ArrayList<>(List.of(""));
        sounds.addAll(SOUNDS);
        if (!sounds.contains(sound)) sounds.add(sound);
        return sounds;
    }

    private String soundName(String candidate) {
        if (candidate.isEmpty()) return form.text("sound.none");
        return SOUNDS.contains(candidate) ? form.text("sound." + candidate) : candidate;
    }

}
