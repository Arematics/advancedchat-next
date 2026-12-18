package com.arematics.advancedchat.app;

import java.time.InstantSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.MessageIntake;
import com.arematics.advancedchat.core.MessagePipeline;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.FontMeasurer;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.MinecraftActions;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.ui.OwoUiScreens;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

/** Connects the pure modules with the adapters. */
public class AdvancedChat {

    private static final int HISTORY_CAPACITY = 5000;

    private final TextConverter converter = new TextConverter();
    private final MessageHistory history = new MessageHistory(HISTORY_CAPACITY, 0);
    private final MessagePipeline pipeline;
    private final ClientActions actions;
    private final TextMeasurer measurer;
    private final UiScreens screens;

    public AdvancedChat(@NotNull Minecraft minecraft, @NotNull Logger logger) {
        this.pipeline = new MessagePipeline((id, exception) -> logger.error("Processor {} failed", id, exception));
        this.actions = new MinecraftActions(minecraft);
        this.measurer = new FontMeasurer(minecraft.font, converter);
        this.screens = new OwoUiScreens(minecraft, converter::toComponent);

        ChatWindow window = new ChatWindow(history, measurer, InstantSource.system());
        history.addListener(window);

        ChatHook chat = (ChatHook) minecraft.gui.hud.getChat();
        chat.advancedchat$connect(
                new MessageReader(minecraft, new MessageIntake(pipeline, history), converter),
                new ChatOverlay(minecraft, window, converter, logger)
        );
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
