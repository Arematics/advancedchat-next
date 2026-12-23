package com.arematics.advancedchat.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.platform.Servers;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.MessageIntake;
import com.arematics.advancedchat.core.MessagePipeline;
import com.arematics.advancedchat.core.NameHighlighter;
import com.arematics.advancedchat.core.SenderFinder;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.config.SettingsLink;
import com.arematics.advancedchat.core.config.SettingsScreen;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterScreens;
import com.arematics.advancedchat.core.filter.Filters;
import com.arematics.advancedchat.core.input.Calculator;
import com.arematics.advancedchat.core.input.InputAssistant;
import com.arematics.advancedchat.core.input.Mentions;
import com.arematics.advancedchat.core.input.Shortcode;
import com.arematics.advancedchat.core.input.ShortcodeFile;
import com.arematics.advancedchat.core.input.ShortcodeScreen;
import com.arematics.advancedchat.core.input.Shortcodes;
import com.arematics.advancedchat.core.layout.ChatLayout;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.FreezableChat;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.LayoutActions;
import com.arematics.advancedchat.core.layout.LayoutFilterTabs;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.core.menu.MenuEntry;
import com.arematics.advancedchat.core.menu.MessageActions;
import com.arematics.advancedchat.core.profile.ConfigScreen;
import com.arematics.advancedchat.core.profile.Profile;
import com.arematics.advancedchat.core.profile.ProfileData;
import com.arematics.advancedchat.core.profile.ProfileFiles;
import com.arematics.advancedchat.core.profile.ProfilePage;
import com.arematics.advancedchat.core.profile.Profiles;
import com.arematics.advancedchat.core.profile.ServerSource;
import com.arematics.advancedchat.core.profile.ServersScreen;
import com.arematics.advancedchat.core.profile.SetupPreview;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOpener;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.FontMeasurer;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.InputAdapter;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.MinecraftActions;
import com.arematics.advancedchat.platform.MinecraftNotifier;
import com.arematics.advancedchat.platform.MinecraftPlayers;
import com.arematics.advancedchat.platform.MinecraftServers;
import com.arematics.advancedchat.platform.MinecraftSymbols;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.platform.Textures;
import com.arematics.advancedchat.ui.OwoUiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Connects the pure modules with the adapters. */
public class AdvancedChat {

    /** Filters can ask for the sender, so it has to be known before. */
    private static final int SENDER_ORDER = 0;
    private static final int FILTER_ORDER = 100;
    /** Filters may change the text in which the name is colored. */
    private static final int NAME_ORDER = 200;

    private final TextConverter converter = new TextConverter();
    private final Settings settings = new Settings();
    private final ProfileFiles profileFiles;
    private final Logger logger;
    private final MessageHistory history;
    private final ChatLayout layout;
    private final FreezableChat shownChat;
    private final ShortcodeFile shortcodeFile;
    private final Shortcodes shortcodes;
    private final InputAssistant input;
    private final SenderFinder senderFinder;
    private final NameHighlighter nameHighlighter;
    private final Players players;
    private final Symbols symbols;
    private final Filters filters;
    private final FilterScreens filterScreens;
    private final MessageActions messageActions;
    private final Textures textures;
    private final ChatOverlay overlay;
    private final MessagePipeline pipeline;
    private final ClientActions actions;
    private final TextMeasurer measurer;
    private final UiScreens screens;
    private final Minecraft minecraft;
    private final Notifier notifier;
    private final Profiles profiles;
    private final Servers servers;
    private final ServerLink serverLink;
    private final ChatOpener opener;
    private @Nullable Connection connection;
    private UiTheme theme = UiTheme.DEFAULT;
    private Runnable settingsRefresh = () -> { };
    private Runnable tabEditorRefresh = () -> { };

    public AdvancedChat(@NotNull Minecraft minecraft, @NotNull Logger logger, @NotNull Path folder) {
        this.minecraft = minecraft;
        this.servers = new MinecraftServers(minecraft);
        this.opener = new ChatOpener(minecraft);
        this.logger = logger;
        this.profileFiles = new ProfileFiles(
                folder, (name, exception) -> logger.error("Could not read or save {}.json", name, exception)
        );
        this.profiles = new Profiles(profileFiles.read(), new ProfileListener());
        Profile profile = profiles.active();
        loadSettings(profile);
        this.shortcodeFile = new ShortcodeFile(folder.resolve("shortcodes.json"));

        this.pipeline = new MessagePipeline((id, exception) -> logger.error("Processor {} failed", id, exception));
        this.actions = new MinecraftActions(minecraft);
        this.measurer = new FontMeasurer(minecraft.font, converter);
        this.textures = Textures.create(minecraft);
        this.symbols = new MinecraftSymbols(minecraft);
        this.screens = createScreens(minecraft, converter, textures, symbols, () -> theme);

        this.history = new MessageHistory(
                settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE)
        );
        this.notifier = new MinecraftNotifier(minecraft, converter);
        this.filters = new Filters(profile.filters(), () -> serverAddress(minecraft), notifier, InstantSource.system());
        this.layout = new ChatLayout(
                history, measurer, InstantSource.system(), ChatStyle.of(settings), profile.layout(), new Actions()
        );
        this.players = new MinecraftPlayers(minecraft);
        this.senderFinder = new SenderFinder(players);
        this.filterScreens = new FilterScreens(
                screens, filters, history, I18n::get, measurer, actions, notifier,
                new LayoutFilterTabs(layout, I18n::get), symbols, this::saveFilters
        );
        this.messageActions = new MessageActions(actions, history, I18n::get, filterScreens::openNew);
        pipeline.register("filters", FILTER_ORDER, filters);
        this.nameHighlighter = new NameHighlighter(players, notifier, InstantSource.system());
        pipeline.register("own_name", NAME_ORDER, nameHighlighter);

        this.shownChat = new FreezableChat(layout);
        this.overlay = new ChatOverlay(minecraft, shownChat, converter, textures, logger);
        history.addListener(layout);

        pipeline.register("sender", SENDER_ORDER, senderFinder);
        configureSenderFinder();

        this.shortcodes = new Shortcodes(loadShortcodes());
        this.input = new InputAssistant(
                shortcodes,
                () -> settings.get(ChatSettings.SHORTCODES),
                () -> settings.get(ChatSettings.COLOR_CODES),
                (id, exception) -> logger.error("Suggestions {} failed", id, exception)
        );
        input.register("mentions", () -> settings.get(ChatSettings.MENTIONS), new Mentions(players));
        input.register("calculator", () -> settings.get(ChatSettings.CALCULATOR), new Calculator());

        this.serverLink = new ServerLink(
                profiles, InstantSource.system(),
                problem -> logger.warn("Problem with a message of the server: {}", problem)
        );

        MessageIntake intake = new MessageIntake(
                pipeline, history, () -> settings.get(ChatSettings.CLEAR_ON_LEAVE)
        );
        ChatHook chat = (ChatHook) minecraft.gui.hud.getChat();
        chat.advancedchat$connect(
                new MessageReader(minecraft, intake, converter),
                overlay,
                new InputAdapter(input, converter)
        );
        useProfile(profile);
    }

    static @NotNull UiScreens createScreens(
            @NotNull Minecraft minecraft,
            @NotNull TextConverter converter,
            @NotNull Textures textures,
            @NotNull Symbols symbols,
            @NotNull Supplier<UiTheme> theme
    ) {
        return new OwoUiScreens(
                minecraft, converter::toComponent,
                graphics -> new GuiCanvas(graphics, minecraft.font, converter, textures, GuiCanvas.Pointer.NONE),
                symbols, theme
        );
    }

    public void openSettings() {
        List<SettingsLink> links = List.of(
                new SettingsLink("filters", null, this::openFilters),
                new SettingsLink("shortcodes", "input", this::openShortcodes)
        );
        settingsRefresh = SettingsScreen.open(
                screens, new ProfilePage(profiles, servers, I18n::get, this::openServerConfig, this::openServers),
                ChatSettings.PAGES, links, settings, I18n::get, measurer, players.ownName(),
                this::applySettings
        );
    }

    public void openServerConfig() {
        // The settings may be open and have changes the screen asks about
        applySettings();
        // Whoever looks at it already does not have to be asked again
        profiles.takeQuestion();
        SetupPreview preview = new SetupPreview(measurer, symbols, I18n::get);
        ConfigScreen.open(
                screens, profiles, shownChat, preview, I18n::get, settings.get(ChatSettings.SERVER_THEME)
        );
    }

    private void openServers() {
        ServersScreen.open(screens, profiles, servers, I18n::get, () -> settingsRefresh.run());
    }

    /** Servers behind a proxy are one server: the connection stays, so changing between them means nothing here. */
    void joinServer(Connection connection) {
        if (connection == this.connection) return;

        this.connection = connection;
        profiles.join(serverAddress(minecraft));
    }

    void receiveFromServer(String message) {
        serverLink.receive(message);
    }

    void tick() {
        // The event for leaving comes from another thread, and the game drops waiting tasks while it disconnects
        if (connection != null && !connection.isConnected()) {
            connection = null;
            profiles.leave();
        }

        if (isPlaying() && profiles.takeQuestion()) openServerConfig();
    }

    /** @return whether the player is in a world without any screen */
    boolean isPlaying() {
        return minecraft.player != null && minecraft.gui.screen() == null;
    }

    /** @return whether messages stay now */
    boolean toggleAlwaysVisible() {
        boolean visible = !settings.get(ChatSettings.ALWAYS_VISIBLE);
        settings.choose(ChatSettings.ALWAYS_VISIBLE, Boolean.toString(visible));
        applySettings();
        return visible;
    }

    public void openFilters() {
        filterScreens.open(ProfilePage.nameOf(profiles.active(), I18n::get));
    }

    public void openShortcodes() {
        ShortcodeScreen.open(screens, I18n::get, shortcodes.list(), changed -> {
            shortcodes.set(changed);
            try {
                shortcodeFile.write(changed);
            } catch (IOException exception) {
                logger.error("Could not save the shortcodes", exception);
            }
        });
    }

    private List<Shortcode> loadShortcodes() {
        try {
            return shortcodeFile.read();
        } catch (IOException exception) {
            logger.error("Could not read the shortcodes, using the defaults", exception);
            return Shortcode.DEFAULTS;
        }
    }

    private void useProfile(Profile profile) {
        loadSettings(profile);
        ServerSource server = profile.server();
        filters.setServerFilters(server == null ? List.of() : server.config().filters());
        filters.set(profile.filters());
        layout.setLayout(profile.layout());
        layout.refreshTabs();
        useSettings();
        settingsRefresh.run();
    }

    private void loadSettings(Profile profile) {
        ServerSource server = profile.server();
        settings.load(Layer.SERVER, server == null ? Map.of() : server.config().settings());
        settings.load(Layer.USER, profile.settings());
    }

    private void saveFilters(List<ChatFilter> changed) {
        layout.refreshTabs();
        tabEditorRefresh.run();
        profiles.setFilters(changed);
    }

    /** @return an empty text in single player */
    private static String serverAddress(Minecraft minecraft) {
        ServerData server = minecraft.getCurrentServer();
        return server == null ? "" : server.ip;
    }

    private void applySettings() {
        useSettings();
        profiles.setSettings(settings.values(Layer.USER));
    }

    private void useSettings() {
        theme = settings.get(ChatSettings.SERVER_THEME) ? profiles.active().look() : UiTheme.DEFAULT;
        layout.setTheme(theme);
        history.configure(settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE));
        layout.setStyle(ChatStyle.of(settings));
        configureSenderFinder();
        nameHighlighter.configure(
                settings.get(ChatSettings.HIGHLIGHT_NAME), settings.get(ChatSettings.NAME_COLOR),
                settings.get(ChatSettings.NAME_SOUND)
        );
    }

    private void configureSenderFinder() {
        senderFinder.configure(settings.get(ChatSettings.FIND_SENDER), settings.get(ChatSettings.SENDER_PATTERN));
    }

    @NotNull ChatOpener opener() {
        return opener;
    }

    @NotNull Notifier notifier() {
        return notifier;
    }

    public @NotNull Shortcodes shortcodes() {
        return shortcodes;
    }

    public @NotNull Filters filters() {
        return filters;
    }

    public @NotNull ChatLayout layout() {
        return layout;
    }

    public @NotNull ChatOverlay overlay() {
        return overlay;
    }

    public @NotNull Settings settings() {
        return settings;
    }

    public @NotNull Profiles profiles() {
        return profiles;
    }

    public @NotNull Textures textures() {
        return textures;
    }

    public @NotNull UiTheme theme() {
        return theme;
    }

    public @NotNull TextConverter converter() {
        return converter;
    }

    public @NotNull MessageHistory history() {
        return history;
    }

    public @NotNull MessagePipeline pipeline() {
        return pipeline;
    }

    public @NotNull ClientActions actions() {
        return actions;
    }

    public @NotNull TextMeasurer measurer() {
        return measurer;
    }

    public @NotNull UiScreens screens() {
        return screens;
    }

    private class ProfileListener implements Profiles.Listener {

        @Override
        public void use(@NotNull Profile profile) {
            useProfile(profile);
        }

        @Override
        public void save(@NotNull ProfileData data) {
            profileFiles.write(data);
        }

        @Override
        public void updated(@NotNull ServerConfig config, boolean newLogo) {
            showToast(config, newLogo ? "new_logo" : "updated");
        }

        @Override
        public void offered(@NotNull ServerConfig config, boolean update) {
            showToast(config, update ? "update" : "new");
        }

        private void showToast(ServerConfig config, String text) {
            notifier.showToast(ChatText.of(config.name()), ChatText.of(I18n.get("advancedchat.server.toast." + text)));
        }

    }

    private class Actions implements LayoutActions {

        @Override
        public void save(@NotNull Layout changed) {
            profiles.setLayout(changed);
        }

        @Override
        public void edit(@NotNull String tab) {
            tabEditorRefresh = TabEditor.open(
                    screens, layout, history, filters, AdvancedChat.this::openFilters, I18n::get, measurer, tab
            );
        }

        @Override
        public void openSettings() {
            AdvancedChat.this.openSettings();
        }

        @Override
        public boolean finds(@NotNull String filter, @NotNull ChatMessage message) {
            return filters.finds(filter, message);
        }

        @Override
        public @NotNull String text(@NotNull String key) {
            return I18n.get(key);
        }

        @Override
        public @NotNull ChatTab createTab() {
            return ChatTab.create(I18n.get("advancedchat.tab.new"));
        }

        @Override
        public @NotNull String nameOf(@NotNull ChatTab tab) {
            return TabEditor.nameOf(tab, I18n::get);
        }

        @Override
        public @NotNull List<MenuEntry> menuOf(@NotNull ChatMessage message, @NotNull Consumer<String> writeCommand) {
            return messageActions.of(message, writeCommand);
        }

    }

}
