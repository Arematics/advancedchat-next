package com.arematics.advancedchat.app;

import java.io.IOException;
import java.time.InstantSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.MessageIntake;
import com.arematics.advancedchat.core.MessagePipeline;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.config.SettingsFile;
import com.arematics.advancedchat.core.config.SettingsScreen;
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
    private final ChatWindow window;
    private final MessagePipeline pipeline;
    private final ClientActions actions;
    private final TextMeasurer measurer;
    private final UiScreens screens;

    public AdvancedChat(@NotNull Minecraft minecraft, @NotNull Logger logger, @NotNull SettingsFile settingsFile) {
        this.logger = logger;
        this.settingsFile = settingsFile;
        loadSettings();

        this.pipeline = new MessagePipeline((id, exception) -> logger.error("Processor {} failed", id, exception));
        this.actions = new MinecraftActions(minecraft);
        this.measurer = new FontMeasurer(minecraft.font, converter);
        this.screens = new OwoUiScreens(minecraft, converter::toComponent, graphics ->
                new GuiCanvas(graphics, minecraft.font, converter, GuiCanvas.Pointer.NONE));

        this.history = new MessageHistory(
                settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE)
        );
        this.window = new ChatWindow(history, measurer, InstantSource.system(), ChatStyle.of(settings));
        history.addListener(window);

        MessageIntake intake = new MessageIntake(
                pipeline, history, () -> settings.get(ChatSettings.CLEAR_ON_LEAVE)
        );
        ChatHook chat = (ChatHook) minecraft.gui.hud.getChat();
        chat.advancedchat$connect(
                new MessageReader(minecraft, intake, converter),
                new ChatOverlay(minecraft, window, converter, logger)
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

    private void applySettings() {
        history.configure(settings.get(ChatSettings.HISTORY_SIZE), settings.get(ChatSettings.STACK_RANGE));
        window.setStyle(ChatStyle.of(settings));
        try {
            settingsFile.write(settings.values(Layer.USER));
        } catch (IOException exception) {
            logger.error("Could not save the settings", exception);
        }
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

}
