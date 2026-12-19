package com.arematics.advancedchat.app;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** A button for the settings in the chat options of the game. */
class SettingsAccess {

    private static final int BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MARGIN = 6;

    private final Runnable openSettings;

    SettingsAccess(@NotNull Runnable openSettings) {
        this.openSettings = openSettings;
    }

    void register() {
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
