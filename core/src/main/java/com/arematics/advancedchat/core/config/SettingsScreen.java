package com.arematics.advancedchat.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.api.config.SettingsPage;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.profile.ProfilePage;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Pages on the left, settings of the page or search results on the right, a preview below. Changes apply on closing. */
public class SettingsScreen implements UiHandler {

    private static final String SEARCH = "search";
    private static final String UNDO = "undo";
    private static final String PAGE = "page:";
    private static final String PROFILE = "profile";
    private static final String LINK = "link:";
    private static final String RESET = "reset:";
    private static final String ROW = "row:";
    private static final String STATUS = "status:";

    private static final int PAGES_WIDTH = 80;
    private static final int PROFILES_WIDTH = 151;
    private static final int STATUS_WIDTH = 60;
    private static final int MAX_SEARCH_LENGTH = 50;

    private static final TextStyle MISTAKE = TextStyle.EMPTY.withColor(0xFF5555);
    private static final TextStyle DESCRIPTION = Form.DESCRIPTION;

    private final ProfilePage profilePage;
    private final List<SettingsPage> pages;
    private final List<SettingsLink> links;
    private final Settings settings;
    private final Translator translator;
    private final Runnable onClose;
    private final ChatPreview preview;
    private UiView view;
    /** Null while the page of the profile is open. */
    private @Nullable SettingsPage page;
    private String search = "";

    private SettingsScreen(
            ProfilePage profilePage,
            List<SettingsPage> pages,
            List<SettingsLink> links,
            Settings settings,
            Translator translator,
            TextMeasurer measurer,
            Runnable onClose
    ) {
        this.profilePage = profilePage;
        this.pages = pages;
        this.links = links;
        this.settings = settings;
        this.translator = translator;
        this.onClose = onClose;
        this.preview = new ChatPreview(settings, measurer, translator);
        this.page = profilePage.isWaiting() ? null : pages.getFirst();
    }

    /**
     * @param onClose stores and applies the settings
     * @return to call after something else has changed the settings
     */
    public static @NotNull Runnable open(
            @NotNull UiScreens screens,
            @NotNull ProfilePage profilePage,
            @NotNull List<SettingsPage> pages,
            @NotNull List<SettingsLink> links,
            @NotNull Settings settings,
            @NotNull Translator translator,
            @NotNull TextMeasurer measurer,
            @NotNull Runnable onClose
    ) {
        settings.forgetChanges();
        SettingsScreen screen = new SettingsScreen(profilePage, pages, links, settings, translator, measurer, onClose);
        ChatText title = ChatText.of(translator.translate("advancedchat.settings.title"));
        screen.view = screens.open(title, screen.content(), screen);
        return screen::refresh;
    }

    @Override
    public void onClick(@NotNull String id) {
        if (id.equals(UNDO)) {
            undo();
        } else if (id.startsWith(ProfilePage.PREFIX)) {
            // It may show or replace what is not stored yet
            onClose.run();
            boolean isDifferent = profilePage.onClick(id, view);
            // The next thing to do is to give it a name
            if (profilePage.isCreate(id)) show(null);
            if (isDifferent) refresh();
        } else if (id.equals(PAGE + PROFILE)) {
            show(null);
        } else if (id.startsWith(PAGE)) {
            pages.stream().filter(candidate -> id.equals(PAGE + candidate.id())).findFirst().ifPresent(this::show);
        } else if (id.startsWith(LINK)) {
            links.stream().filter(link -> id.equals(LINK + link.id())).findFirst().ifPresent(link -> link.open().run());
        } else if (id.startsWith(RESET)) {
            find(id.substring(RESET.length())).ifPresent(this::reset);
        }
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        if (id.startsWith(ProfilePage.PREFIX)) {
            onClose.run();
            profilePage.onChange(id, value);
            // The field for the name stays, otherwise typing would end after one letter
            if (profilePage.isChoice(id)) {
                refresh();
            } else {
                view.replace("profiles", profilePage.choice());
            }
            return;
        }
        if (id.equals(SEARCH)) {
            search = value.strip();
            view.replace("pages", pageList());
            view.replace("options", options());
            return;
        }
        find(id).ifPresent(setting -> {
            try {
                settings.choose(setting, value);
            } catch (IllegalArgumentException exception) {
                // Half typed patterns are normal, the last correct one stays
                view.replace(STATUS + id, statusText(ChatText.of(text("settings.mistake"), MISTAKE)));
                return;
            }
            // The control itself stays untouched, otherwise a slider would be lost while it is dragged
            view.replace(STATUS + id, status(setting));
            changed();
        });
    }

    @Override
    public void onClose() {
        onClose.run();
    }

    private void show(@Nullable SettingsPage selected) {
        page = selected;
        profilePage.forgetQuestion();
        search = "";
        view.replace("search", searchInput());
        view.replace("pages", pageList());
        view.replace("options", options());
    }

    private void refresh() {
        view.replace("profiles", profilePage.choice());
        view.replace("options", options());
        changed();
    }

    private void reset(Setting<?> setting) {
        settings.forget(setting);
        view.replace(ROW + setting.key(), row(setting));
        changed();
    }

    private void undo() {
        String key = settings.undo();
        if (key == null) return;

        find(key).filter(visible()::contains).ifPresent(setting -> view.replace(ROW + key, row(setting)));
        changed();
    }

    private void changed() {
        preview.refresh();
        view.replace("undo", undoButton());
    }

    private UiNode content() {
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.Sized(PROFILES_WIDTH, new UiNode.Slot("profiles", profilePage.choice())),
                        new UiNode.Slot("search", searchInput()),
                        new UiNode.Slot("undo", undoButton())
                )),
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.Sized(PAGES_WIDTH, new UiNode.Slot("pages", pageList())),
                        new UiNode.Group(Direction.COLUMN, false, List.of(
                                new UiNode.Slot("options", options()),
                                new UiNode.Drawing(ChatPreview.LINES * ChatPreview.LINE_HEIGHT, preview)
                        ))
                ))
        ));
    }

    private UiNode searchInput() {
        return new UiNode.TextInput(SEARCH, search, MAX_SEARCH_LENGTH, text("settings.search"));
    }

    private UiNode undoButton() {
        Look look = settings.canUndo() ? Look.NORMAL : Look.QUIET;
        return new UiNode.Button(UNDO, ChatText.of(text("settings.undo")), look);
    }

    private UiNode pageList() {
        List<UiNode> buttons = new ArrayList<>();
        Look profileLook = search.isEmpty() && page == null ? Look.OPEN_PAGE : Look.PAGE;
        buttons.add(new UiNode.Button(PAGE + PROFILE, ChatText.of(text("page." + PROFILE)), profileLook));
        pages.forEach(candidate -> {
            Look look = search.isEmpty() && candidate == page ? Look.OPEN_PAGE : Look.PAGE;
            buttons.add(new UiNode.Button(PAGE + candidate.id(), ChatText.of(text("page." + candidate.id())), look));
        });
        links.stream()
                .filter(link -> link.page() == null)
                .forEach(link -> buttons.add(
                        new UiNode.Button(LINK + link.id(), ChatText.of(text("page." + link.id())), Look.PAGE)
                ));
        return new UiNode.Group(Direction.COLUMN, true, buttons);
    }

    private UiNode options() {
        if (page == null && search.isEmpty()) return profilePage.content();

        List<UiNode> rows = new ArrayList<>();
        visible().forEach(setting -> rows.add(new UiNode.Slot(ROW + setting.key(), row(setting))));
        links.stream().filter(this::isVisible).forEach(link -> rows.add(row(link)));
        if (rows.isEmpty()) rows.add(new UiNode.Label(ChatText.of(text("settings.nothing_found"), DESCRIPTION)));
        return new UiNode.Group(Direction.COLUMN, true, rows);
    }

    private UiNode row(Setting<?> setting) {
        ChatText label = ChatText.of(name(setting) + "\n").append(ChatText.of(description(setting), DESCRIPTION));
        return new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                new UiNode.Label(label),
                new UiNode.Slot(STATUS + setting.key(), status(setting)),
                control(setting)
        )));
    }

    private UiNode row(SettingsLink link) {
        ChatText label = ChatText.of(text("page." + link.id()) + "\n")
                .append(ChatText.of(text("page." + link.id() + ".description"), DESCRIPTION));
        return new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                new UiNode.Label(label),
                new UiNode.Button(LINK + link.id(), ChatText.of(text("settings.open")))
        )));
    }

    private boolean isVisible(SettingsLink link) {
        if (link.page() == null) return false;
        if (search.isEmpty()) return page != null && link.page().equals(page.id());

        return matches(text("page." + link.id()) + " " + text("page." + link.id() + ".description"));
    }

    private UiNode control(Setting<?> setting) {
        String key = setting.key();
        String value = settings.getText(setting);
        return switch (setting.type()) {
            case SettingType.Toggle ignored -> new UiNode.Toggle(key, ChatText.EMPTY, Boolean.parseBoolean(value));
            case SettingType.Number number ->
                    new UiNode.Slider(key, number.min(), number.max(), number.step(), number.parse(value));
            case SettingType.Color color -> new UiNode.ColorPicker(key, color.parse(value));
            case SettingType.Pattern pattern ->
                    new UiNode.TextInput(key, value, pattern.maxLength(), text("setting." + key + ".hint"));
            case SettingType.Choice choice -> new UiNode.Choice(key, choice.options(), value);
        };
    }

    /** Shows where the value comes from, or offers to give up the own one. */
    private UiNode status(Setting<?> setting) {
        Layer origin = settings.origin(setting);
        if (settings.isChosen(setting)) {
            return new UiNode.Button(RESET + setting.key(), ChatText.of(text("settings.reset")), Look.QUIET);
        }
        if (origin == Layer.DEFAULT) return Form.NOTHING;

        String name = origin.name().toLowerCase(Locale.ROOT);
        return statusText(ChatText.of(text("settings.origin." + name), DESCRIPTION));
    }

    /** A fixed width, so it does not take the room of the description. */
    private UiNode statusText(ChatText text) {
        return new UiNode.Sized(STATUS_WIDTH, new UiNode.Label(text));
    }

    private List<Setting<?>> visible() {
        if (search.isEmpty()) return page == null ? List.of() : page.settings();

        return all().stream().filter(setting -> matches(name(setting) + " " + description(setting))).toList();
    }

    private boolean matches(String text) {
        return text.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    private Optional<Setting<?>> find(String key) {
        return all().stream().filter(setting -> setting.key().equals(key)).findFirst();
    }

    private List<Setting<?>> all() {
        List<Setting<?>> all = new ArrayList<>();
        pages.forEach(candidate -> all.addAll(candidate.settings()));
        return all;
    }

    private String name(Setting<?> setting) {
        return text("setting." + setting.key());
    }

    private String description(Setting<?> setting) {
        return text("setting." + setting.key() + ".description");
    }

    private String text(String key) {
        return translator.translate("advancedchat." + key);
    }

}
