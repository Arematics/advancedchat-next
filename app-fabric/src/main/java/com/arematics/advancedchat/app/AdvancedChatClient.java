package com.arematics.advancedchat.app;

import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdvancedChatClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("advancedchat-next");

    private @Nullable AdvancedChat chat;

    @Override
    public void onInitializeClient() {
        // Font and chat do not exist before the client has started
        Path folder = FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next");
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft ->
                chat = new AdvancedChat(minecraft, LOGGER, folder));

        // Key mappings have to be registered before the client has started
        new SettingsAccess(this::openSettings).register();
        new ChatMouse(() -> chat).register();
    }

    private void openSettings() {
        if (chat != null) chat.openSettings();
    }

    /** @return null until the client has started */
    public @Nullable AdvancedChat chat() {
        return chat;
    }

}
