package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.FreezableChat;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A panel beside the chat, which meanwhile looks as the server suggests. The player only has to say yes or no. */
public class ConfigScreen implements UiHandler {

    private static final String AUTO_UPDATE = "auto_update";
    private static final String LOGO = "logo";
    private static final String KEEP = "keep";
    private static final String ACCEPT = "accept";
    private static final String UPDATE = "update";
    private static final String DECLINE = "decline";
    private static final int MAX_TEXT = 140;
    private static final int LISTED_NAMES = 8;

    private final Profiles profiles;
    private final ServerConfig config;
    private final Translator translator;
    private final FreezableChat chat;
    private final Form form;
    private UiView view;
    private boolean autoUpdate;
    private boolean keepChanges;
    private boolean showLogo;

    private ConfigScreen(Profiles profiles, ServerConfig config, FreezableChat chat, Translator translator) {
        this.chat = chat;
        this.profiles = profiles;
        this.config = config;
        this.translator = translator;
        this.form = new Form("advancedchat.server", translator);
        Profile profile = profiles.profile();
        // On at first: most players want what the server recommends, also later
        this.autoUpdate = profile == null || profile.server().autoUpdate();
        this.keepChanges = true;
        // Off at first: a picture from a stranger needs its own yes
        this.showLogo = profiles.isLogoAllowed(config);
    }

    /**
     * Does nothing if the server has no configuration for the player.
     *
     * @param themed whether the screen already looks as the server suggests
     */
    public static void open(
            @NotNull UiScreens screens,
            @NotNull Profiles profiles,
            @NotNull FreezableChat chat,
            @NotNull SetupPreview preview,
            @NotNull Translator translator,
            boolean themed
    ) {
        ServerConfig config = profiles.latest();
        if (config == null) return;

        ConfigScreen screen = new ConfigScreen(profiles, config, chat, translator);
        UiTheme theme = themed ? config.theme().toUi(screen.showLogo) : null;
        chat.freeze(preview.of(config, profiles.address(), themed));
        screen.view = screens.openPanel(ChatText.of(config.name()), screen.content(), screen, theme, chat);
    }

    @Override
    public void onClick(@NotNull String id) {
        switch (id) {
            case ACCEPT -> profiles.accept(config, autoUpdate, false, showLogo);
            case UPDATE -> profiles.accept(config, autoUpdate, keepChanges, showLogo);
            case DECLINE -> profiles.decline();
            default -> {
                return;
            }
        }
        view.close();
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        boolean on = Boolean.parseBoolean(value);
        if (id.equals(KEEP)) keepChanges = on;
        if (id.equals(LOGO)) {
            showLogo = on;
            profiles.setShowLogo(config, on);
        }
        if (!id.equals(AUTO_UPDATE)) return;

        autoUpdate = on;
        profiles.setAutoUpdate(on);
    }

    @Override
    public void onClose() {
        chat.thaw();
    }

    private UiNode content() {
        Profile profile = profiles.profile();
        boolean accepted = profile != null;
        boolean update = profiles.isUpdateAvailable();

        // The address is known to the mod, the name of the configuration is whatever the server says
        String address = profiles.address().isEmpty() ? form.text("here") : profiles.address();
        String intro = update ? "intro.update" : accepted ? "intro.active" : "intro.new";

        List<UiNode> nodes = new ArrayList<>();
        // Everything in detail is in the hint, the chat already shows most of it
        nodes.add(Form.entry(ChatText.of(form.text(intro, address), Form.DESCRIPTION), contents()));
        // The only part that changes what the player sends, so it does not wait for the mouse
        String written = config.tabs().stream()
                .filter(tab -> !tab.startInput().isBlank())
                .map(tab -> tab.name() + " → " + tab.startInput().strip())
                .collect(Collectors.joining(", "));
        if (!written.isEmpty()) nodes.add(new UiNode.Label(ChatText.of(shorten(written), Form.DESCRIPTION)));

        nodes.add(form.toggle(AUTO_UPDATE, autoUpdate));
        if (config.theme().logo() != null) nodes.add(form.toggle(LOGO, showLogo));
        if (update && profile.isChanged()) nodes.add(form.toggle(KEEP, keepChanges));
        List<UiNode> buttons = buttons(accepted, update);
        if (!buttons.isEmpty()) nodes.add(new UiNode.Group(Direction.ROW, false, buttons));
        return new UiNode.Group(Direction.COLUMN, false, nodes);
    }

    /** The panel has to stay small. */
    private static String shorten(String text) {
        return text.length() <= MAX_TEXT ? text : text.substring(0, MAX_TEXT) + "…";
    }

    private List<UiNode> buttons(boolean accepted, boolean update) {
        if (!accepted) return List.of(button(ACCEPT, Look.MAIN), button(DECLINE, Look.QUIET));
        return update ? List.of(button(UPDATE, Look.MAIN)) : List.of();
    }

    private UiNode button(String id, Look look) {
        return new UiNode.Button(id, ChatText.of(form.text(id)), look);
    }

    private String contents() {
        List<String> lines = new ArrayList<>();
        if (!config.description().isEmpty()) lines.add(shorten(config.description()));
        addLine(lines, "tabs", config.tabs().stream().map(this::nameOf).toList());
        addLine(lines, "filters", config.filters().stream().map(this::nameOf).toList());
        addLine(lines, "settings", config.settings().entrySet().stream()
                .map(entry -> translator.translate("advancedchat.setting." + entry.getKey())
                              + ": " + value(entry.getValue()))
                .sorted()
                .toList());
        return String.join("\n", lines);
    }

    private void addLine(List<String> lines, String key, List<String> names) {
        if (names.isEmpty()) return;

        String listed = String.join(", ", names.subList(0, Math.min(names.size(), LISTED_NAMES)));
        lines.add(form.text(key, names.size()) + ": " + listed + (names.size() > LISTED_NAMES ? ", …" : ""));
    }

    private String nameOf(ChatTab tab) {
        return config.placementOf(tab.id()) == null ? tab.name() : tab.name() + " (" + form.text("own_window") + ")";
    }

    private String nameOf(ChatFilter filter) {
        return filter.name().isBlank() ? filter.condition().text() : filter.name();
    }

    private String value(@Nullable String value) {
        if ("true".equals(value)) return form.text("on");
        return "false".equals(value) ? form.text("off") : value;
    }

}
