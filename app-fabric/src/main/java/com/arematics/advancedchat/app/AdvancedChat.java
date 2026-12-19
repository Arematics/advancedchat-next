package com.arematics.advancedchat.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Players;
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
import com.arematics.advancedchat.core.SenderFinder;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.config.SettingsFile;
import com.arematics.advancedchat.core.config.SettingsLink;
import com.arematics.advancedchat.core.config.SettingsScreen;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterFile;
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
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.LayoutActions;
import com.arematics.advancedchat.core.layout.LayoutFile;
import com.arematics.advancedchat.core.layout.LayoutFilterTabs;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.core.menu.MenuEntry;
import com.arematics.advancedchat.core.menu.MessageActions;
import com.arematics.advancedchat.core.server.ConfigScreen;
import com.arematics.advancedchat.core.server.KnownServer;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerConfigs;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.core.server.ServerProfile;
import com.arematics.advancedchat.core.server.ServerProfileFile;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.FontMeasurer;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.InputAdapter;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.MinecraftActions;
import com.arematics.advancedchat.platform.MinecraftNotifier;
import com.arematics.advancedchat.platform.MinecraftPlayers;
import com.arematics.advancedchat.platform.MinecraftSymbols;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.platform.Textures;
import com.arematics.advancedchat.ui.OwoUiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Connects the pure modules with the adapters. */
public class AdvancedChat {

    /** Filters can ask for the sender, so it has to be known before. */
    private static final int SENDER_ORDER = 0;
    private static final int FILTER_ORDER = 100;

    private final TextConverter converter = new TextConverter();
    private final Settings settings = new Settings();
    private final SettingsFile settingsFile;
    private final Logger logger;
    private final MessageHistory history;
    private final LayoutFile layoutFile;
    private final ChatLayout layout;
    private final FilterFile filterFile;
    private final ShortcodeFile shortcodeFile;
    private final Shortcodes shortcodes;
    private final InputAssistant input;
    private final SenderFinder senderFinder;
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
    private final ServerProfileFile serverFile;
    private final ServerConfigs serverConfigs;
    private final ServerLink serverLink;
    private Layout ownLayout;
    private UiTheme theme = UiTheme.DEFAULT;
    private @Nullable ServerProfile usedProfile;
    private Runnable settingsRefresh = () -> { };
    private Runnable tabEditorRefresh = () -> { };

    public AdvancedChat(@NotNull Minecraft minecraft, @NotNull Logger logger, @NotNull Path folder) {
        this.minecraft = minecraft;
        this.logger = logger;
        this.settingsFile = new SettingsFile(folder.resolve("settings.json"));
        this.layoutFile = new LayoutFile(folder.resolve("layout.json"));
        this.filterFile = new FilterFile(folder.resolve("filters.json"));
        this.shortcodeFile = new ShortcodeFile(folder.resolve("shortcodes.json"));
        this.serverFile = new ServerProfileFile(folder.resolve("servers.json"));
        loadSettings();

        this.pipeline = new MessagePipeline((id, exception) -> logger.error("Processor {} failed", id, exception));
        this.actions = new MinecraftActions(minecraft);
        this.measurer = new FontMeasurer(minecraft.font, converter);
        this.textures = Textures.create(minecraft);
        Symbols symbols = new MinecraftSymbols(minecraft);
        this.screens = createScreens(minecraft, converter, textures, symbols, () -> theme);

        this.history = new MessageHistory(
                settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE)
        );
        this.notifier = new MinecraftNotifier(minecraft, converter);
        this.filters = new Filters(loadFilters(), () -> serverAddress(minecraft), notifier, InstantSource.system());
        this.ownLayout = loadLayout();
        this.layout = new ChatLayout(
                history, measurer, InstantSource.system(), ChatStyle.of(settings), ownLayout, new Actions()
        );
        Players players = new MinecraftPlayers(minecraft);
        this.senderFinder = new SenderFinder(players);
        this.filterScreens = new FilterScreens(
                screens, filters, history, I18n::get, measurer, actions, notifier,
                new LayoutFilterTabs(layout, I18n::get), symbols, this::saveFilters
        );
        this.messageActions = new MessageActions(actions, history, I18n::get, filterScreens::openNew);
        pipeline.register("filters", FILTER_ORDER, filters);

        this.overlay = new ChatOverlay(minecraft, layout, converter, textures, logger);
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

        this.serverConfigs = new ServerConfigs(loadServers(), () -> ownLayout, new ServerListener());
        this.serverLink = new ServerLink(
                serverConfigs, InstantSource.system(),
                problem -> logger.warn("Ignored a message of the server: {}", problem)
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
        List<SettingsLink> links = new ArrayList<>();
        links.add(new SettingsLink("filters", null, this::openFilters));
        links.add(new SettingsLink("shortcodes", "input", this::openShortcodes));
        if (serverConfigs.latest() != null) links.add(new SettingsLink("server", null, this::openServerConfig));
        settingsRefresh = SettingsScreen.open(
                screens, ChatSettings.PAGES, links, settings, I18n::get, measurer, this::applySettings
        );
    }

    public void openServerConfig() {
        // The settings may be open and have changes the screen asks about
        applySettings();
        ConfigScreen.open(screens, serverConfigs, I18n::get, settings.get(ChatSettings.SERVER_THEME));
    }

    void joinServer() {
        serverConfigs.join(serverAddress(minecraft));
    }

    void receiveFromServer(String message) {
        serverLink.receive(message);
    }

    void tick() {
        // The event for leaving comes from another thread, and the game drops waiting tasks while it disconnects
        if (minecraft.level == null) serverConfigs.leave();

        boolean screenFree = minecraft.player != null && minecraft.gui.screen() == null;
        if (screenFree && serverConfigs.takeQuestion()) openServerConfig();
    }

    private Map<String, KnownServer> loadServers() {
        try {
            return serverFile.read();
        } catch (IOException exception) {
            logger.error("Could not read what is known about servers, asking again", exception);
            return Map.of();
        }
    }

    public void openFilters() {
        filterScreens.open();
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

    private void loadSettings() {
        try {
            settings.load(Layer.USER, settingsFile.read());
        } catch (IOException exception) {
            logger.error("Could not read the settings, using the defaults", exception);
        }
    }

    private void saveFilters(List<ChatFilter> changed) {
        layout.refreshTabs();
        tabEditorRefresh.run();
        try {
            filterFile.write(changed);
        } catch (IOException exception) {
            logger.error("Could not save the filters", exception);
        }
    }

    private List<ChatFilter> loadFilters() {
        try {
            return filterFile.read();
        } catch (IOException exception) {
            logger.error("Could not read the filters, starting without any", exception);
            return List.of();
        }
    }

    /** @return an empty text in single player */
    private static String serverAddress(Minecraft minecraft) {
        ServerData server = minecraft.getCurrentServer();
        return server == null ? "" : server.ip;
    }

    private Layout loadLayout() {
        try {
            Layout stored = layoutFile.read();
            if (stored != null) return stored;
        } catch (IOException exception) {
            logger.error("Could not read tabs and windows, starting with a single one", exception);
        }
        return Layout.of(ChatTab.create(""));
    }

    private void applySettings() {
        useSettings();
        serverConfigs.setChanges(settings.values(Layer.USER_ON_SERVER));
        try {
            settingsFile.write(settings.values(Layer.USER));
        } catch (IOException exception) {
            logger.error("Could not save the settings", exception);
        }
    }

    private void useSettings() {
        boolean themed = usedProfile != null && settings.get(ChatSettings.SERVER_THEME);
        theme = themed ? usedProfile.look() : UiTheme.DEFAULT;
        layout.setTheme(theme);
        history.configure(settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE));
        layout.setStyle(ChatStyle.of(settings));
        configureSenderFinder();
    }

    private void configureSenderFinder() {
        senderFinder.configure(settings.get(ChatSettings.FIND_SENDER), settings.get(ChatSettings.SENDER_PATTERN));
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

    public @NotNull ServerConfigs serverConfigs() {
        return serverConfigs;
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

    private class ServerListener implements ServerConfigs.Listener {

        @Override
        public void use(@Nullable ServerProfile profile) {
            usedProfile = profile;
            settings.load(Layer.SERVER, profile == null ? Map.of() : profile.config().settings());
            settings.load(Layer.USER_ON_SERVER, profile == null ? Map.of() : profile.changes());
            filters.setServerFilters(profile == null ? List.of() : profile.config().filters());
            layout.setLayout(profile == null || profile.layout() == null ? ownLayout : profile.layout());
            layout.refreshTabs();
            settings.forgetChanges();
            settingsRefresh.run();
            useSettings();
        }

        @Override
        public void save(@NotNull Map<String, KnownServer> servers) {
            try {
                serverFile.write(servers);
            } catch (IOException exception) {
                logger.error("Could not save the decisions about servers", exception);
            }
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
            if (serverConfigs.setLayout(changed)) return;

            ownLayout = changed;
            try {
                layoutFile.write(changed);
            } catch (IOException exception) {
                logger.error("Could not save tabs and windows", exception);
            }
        }

        @Override
        public void edit(@NotNull String tab) {
            tabEditorRefresh = TabEditor.open(
                    screens, layout, history, filters, filterScreens::open, I18n::get, measurer, tab
            );
        }

        @Override
        public void openFilters() {
            filterScreens.open();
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
