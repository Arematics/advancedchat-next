package com.arematics.advancedchat.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.InstantSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.MessageIntake;
import com.arematics.advancedchat.core.MessagePipeline;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.config.SettingsFile;
import com.arematics.advancedchat.core.config.SettingsScreen;
import com.arematics.advancedchat.core.layout.ChatLayout;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.LayoutActions;
import com.arematics.advancedchat.core.layout.LayoutFile;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.FontMeasurer;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.MinecraftActions;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.ui.OwoUiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

/** Connects the pure modules with the adapters. */
public class AdvancedChat {

    private final TextConverter converter = new TextConverter();
    private final Settings settings = new Settings();
    private final SettingsFile settingsFile;
    private final Logger logger;
    private final MessageHistory history;
    private final LayoutFile layoutFile;
    private final ChatLayout layout;
    private final ChatOverlay overlay;
    private final MessagePipeline pipeline;
    private final ClientActions actions;
    private final TextMeasurer measurer;
    private final UiScreens screens;

    public AdvancedChat(@NotNull Minecraft minecraft, @NotNull Logger logger, @NotNull Path folder) {
        this.logger = logger;
        this.settingsFile = new SettingsFile(folder.resolve("settings.json"));
        this.layoutFile = new LayoutFile(folder.resolve("layout.json"));
        loadSettings();

        this.pipeline = new MessagePipeline((id, exception) -> logger.error("Processor {} failed", id, exception));
        this.actions = new MinecraftActions(minecraft);
        this.measurer = new FontMeasurer(minecraft.font, converter);
        this.screens = new OwoUiScreens(minecraft, converter::toComponent, graphics ->
                new GuiCanvas(graphics, minecraft.font, converter, GuiCanvas.Pointer.NONE));

        this.history = new MessageHistory(
                settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE)
        );
        this.layout = new ChatLayout(
                history, measurer, InstantSource.system(), ChatStyle.of(settings), loadLayout(), new Actions()
        );
        this.overlay = new ChatOverlay(minecraft, layout, converter, logger);
        history.addListener(layout);

        MessageIntake intake = new MessageIntake(
                pipeline, history, () -> settings.get(ChatSettings.CLEAR_ON_LEAVE)
        );
        ChatHook chat = (ChatHook) minecraft.gui.hud.getChat();
        chat.advancedchat$connect(
                new MessageReader(minecraft, intake, converter),
                overlay
        );
    }

    public void openSettings() {
        SettingsScreen.open(screens, ChatSettings.PAGES, settings, I18n::get, measurer, this::applySettings);
    }

    private void loadSettings() {
        try {
            settings.load(Layer.USER, settingsFile.read());
        } catch (IOException exception) {
            logger.error("Could not read the settings, using the defaults", exception);
        }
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
        history.configure(settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE));
        layout.setStyle(ChatStyle.of(settings));
        try {
            settingsFile.write(settings.values(Layer.USER));
        } catch (IOException exception) {
            logger.error("Could not save the settings", exception);
        }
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

    private class Actions implements LayoutActions {

        @Override
        public void save(@NotNull Layout changed) {
            try {
                layoutFile.write(changed);
            } catch (IOException exception) {
                logger.error("Could not save tabs and windows", exception);
            }
        }

        @Override
        public void edit(@NotNull String tab) {
            TabEditor.open(screens, layout, history, I18n::get, measurer, tab);
        }

        @Override
        public @NotNull ChatTab createTab() {
            return ChatTab.create(I18n.get("advancedchat.tab.new"));
        }

        @Override
        public @NotNull String nameOf(@NotNull ChatTab tab) {
            return TabEditor.nameOf(tab, I18n::get);
        }

    }

}
