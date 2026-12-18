package com.arematics.advancedchat.app;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** Ways to the settings: a button in the chat options of the game and a key that is not assigned by default. */
class SettingsAccess {

    private static final int BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MARGIN = 6;

    private final Runnable openSettings;

    SettingsAccess(@NotNull Runnable openSettings) {
        this.openSettings = openSettings;
    }

    void register() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("advancedchat-next", "main")
        );
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.advancedchat-next.settings", InputConstants.UNKNOWN.getValue(), category
        ));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (key.consumeClick()) openSettings.run();
        });
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof ChatOptionsScreen) addButton(screen, width);
        });
    }

    private void addButton(Screen screen, int width) {
        Button button = Button.builder(Component.literal("AdvancedChat"), ignored -> openSettings.run())
                .bounds(width - BUTTON_WIDTH - MARGIN, MARGIN, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build();
        Screens.getWidgets(screen).add(button);
    }

}
