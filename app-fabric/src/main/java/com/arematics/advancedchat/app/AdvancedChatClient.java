package com.arematics.advancedchat.app;

import java.nio.file.Path;
import java.util.List;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.platform.MinecraftSymbols;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.platform.Textures;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdvancedChatClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("advancedchat-next");

    private @Nullable AdvancedChat chat;
    private @Nullable OldVersions oldVersions;
    private boolean warned;

    @Override
    public void onInitializeClient() {
        // Font and chat do not exist before the client has started
        Path folder = FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next");
        ServerChannel.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> {
            List<String> old = OldVersions.find();
            if (!old.isEmpty()) {
                LOGGER.warn("Not started, please remove the old AdvancedChat first: {}", old);
                oldVersions = new OldVersions(minecraft, old);
                return;
            }
            AdvancedChat started = new AdvancedChat(minecraft, LOGGER, folder);
            ServerChannel.listen(started::receiveFromServer);
            chat = started;
        });
        ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> {
            if (chat != null) chat.joinServer(listener.getConnection());
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (chat != null) chat.tick();
            if (oldVersions != null && !warned && minecraft.gui.screen() instanceof TitleScreen) warn(minecraft);
        });

        // Key mappings have to be registered before the client has started
        new Hotkeys(() -> chat, this::openSettings).register();
        new SettingsAccess(this::openSettings).register();
        new ChatMouse(() -> chat).register();
    }

    private void openSettings() {
        if (chat != null) chat.openSettings();
        if (oldVersions != null) warn(Minecraft.getInstance());
    }

    private void warn(Minecraft minecraft) {
        warned = true;
        oldVersions.open(AdvancedChat.createScreens(
                minecraft, new TextConverter(), Textures.create(minecraft), new MinecraftSymbols(minecraft),
                () -> UiTheme.DEFAULT
        ));
    }

    /** @return null until the client has started, or if the old AdvancedChat is installed */
    public @Nullable AdvancedChat chat() {
        return chat;
    }

}
