package com.arematics.advancedchat.app;

import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
        ServerChannel.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> {
            AdvancedChat started = new AdvancedChat(minecraft, LOGGER, folder);
            ServerChannel.listen(started::receiveFromServer);
            chat = started;
        });
        ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> {
            if (chat != null) chat.joinServer();
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (chat != null) chat.tick();
        });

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
