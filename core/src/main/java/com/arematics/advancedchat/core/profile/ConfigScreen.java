package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.List;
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
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shows what a server suggests and lets the player decide about it. */
public class ConfigScreen implements UiHandler {

    private static final String AUTO_UPDATE = "auto_update";
    private static final String LOGO = "logo";
    private static final String KEEP = "keep";
    private static final String ACCEPT = "accept";
    private static final String UPDATE = "update";
    private static final String DECLINE = "decline";

    private final Profiles profiles;
    private final ServerConfig config;
    private final Translator translator;
    private final Form form;
    private UiView view;
    private boolean autoUpdate;
    private boolean keepChanges;
    private boolean showLogo;

    private ConfigScreen(Profiles profiles, ServerConfig config, Translator translator) {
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
            @NotNull Translator translator,
            boolean themed
    ) {
        ServerConfig config = profiles.latest();
        if (config == null) return;

        ConfigScreen screen = new ConfigScreen(profiles, config, translator);
        UiTheme theme = themed ? config.theme().toUi(screen.showLogo) : null;
        screen.view = screens.open(ChatText.of(config.name()), screen.content(), screen, theme);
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

    private UiNode content() {
        Profile profile = profiles.profile();
        boolean accepted = profile != null;
        boolean update = profiles.isUpdateAvailable();

        List<UiNode> nodes = new ArrayList<>();
        // The address is known to the mod, the name of the configuration is whatever the server says
        String address = profiles.address().isEmpty() ? form.text("here") : profiles.address();
        String intro = update ? "intro.update" : accepted ? "intro.active" : "intro.new";
        nodes.add(new UiNode.Label(ChatText.of(form.text(intro, address), Form.DESCRIPTION)));
        nodes.add(new UiNode.Group(Direction.COLUMN, true, contents()));
        if (config.theme().logo() != null) nodes.add(form.toggle(LOGO, showLogo));
        nodes.add(form.toggle(AUTO_UPDATE, autoUpdate));
        if (update && profile.isChanged()) nodes.add(form.toggle(KEEP, keepChanges));
        nodes.add(new UiNode.Group(Direction.ROW, false, buttons(accepted, update)));
        return new UiNode.Group(Direction.COLUMN, false, nodes);
    }

    private List<UiNode> buttons(boolean accepted, boolean update) {
        if (!accepted) return List.of(button(ACCEPT, Look.MAIN), button(DECLINE, Look.QUIET));
        return update ? List.of(button(UPDATE, Look.MAIN)) : List.of();
    }

    private UiNode button(String id, Look look) {
        return new UiNode.Button(id, ChatText.of(form.text(id)), look);
    }

    private List<UiNode> contents() {
        List<UiNode> cards = new ArrayList<>();
        if (!config.description().isEmpty()) cards.add(new UiNode.Label(ChatText.of(config.description())));
        if (config.theme().hasColors()) cards.add(new UiNode.Card(new UiNode.Label(ChatText.of(form.text("theme")))));
        addCard(cards, "tabs", config.tabs().stream().map(this::nameOf).toList());
        addCard(cards, "filters", config.filters().stream().map(this::nameOf).toList());
        addCard(cards, "settings", config.settings().entrySet().stream()
                .map(entry -> translator.translate("advancedchat.setting." + entry.getKey()) + ": " + value(entry.getValue()))
                .sorted()
                .toList());
        return cards;
    }

    private void addCard(List<UiNode> cards, String key, List<String> lines) {
        if (lines.isEmpty()) return;

        ChatText text = ChatText.of(form.text(key, lines.size()))
                .append(ChatText.of("\n" + String.join("\n", lines), Form.DESCRIPTION));
        cards.add(new UiNode.Card(new UiNode.Label(text)));
    }

    /** The player should know what a tab writes into the input. */
    private String nameOf(ChatTab tab) {
        String name = tab.name();
        if (config.placementOf(tab.id()) != null) name += " (" + form.text("own_window") + ")";
        return tab.startInput().isBlank() ? name : name + " → " + tab.startInput();
    }

    private String nameOf(ChatFilter filter) {
        return filter.name().isBlank() ? filter.condition().text() : filter.name();
    }

    private String value(@Nullable String value) {
        if ("true".equals(value)) return form.text("on");
        return "false".equals(value) ? form.text("off") : value;
    }

}
