package com.arematics.advancedchat.app;

import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** Buttons for the settings in the menu and in the chat options of the game. */
class SettingsAccess {

    private static final int BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MARGIN = 6;

    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("advancedchat-next", "logo");
    private static final int ICON_WIDTH = 20;
    private static final int ICON_SIZE = 15;
    private static final int ICON_SPACING = 4;

    private final Runnable openSettings;

    SettingsAccess(@NotNull Runnable openSettings) {
        this.openSettings = openSettings;
    }

    void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof ChatOptionsScreen) addButton(screen, width);
            if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) addIcon(screen, width);
        });
    }

    private void addButton(Screen screen, int width) {
        Button button = Button.builder(Component.literal("AdvancedChat"), ignored -> openSettings.run())
                .bounds(width - BUTTON_WIDTH - MARGIN, MARGIN, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build();
        Screens.getWidgets(screen).add(button);
    }

    /** Joins the row of small buttons, which stays centered. Another mod may have removed it, then a corner is used. */
    private void addIcon(Screen screen, int width) {
        List<AbstractWidget> widgets = Screens.getWidgets(screen);
        Button icon = SpriteIconButton.builder(
                Component.translatable("advancedchat.open_settings"), ignored -> openSettings.run(), true
        ).width(ICON_WIDTH).sprite(LOGO, ICON_SIZE, ICON_SIZE).withTootip().build();

        List<AbstractWidget> row = widgets.stream().filter(SpriteIconButton.class::isInstance).toList();
        if (row.isEmpty()) {
            icon.setPosition(width - ICON_WIDTH - MARGIN, MARGIN);
        } else {
            row.forEach(other -> other.setX(other.getX() - (ICON_WIDTH + ICON_SPACING) / 2));
            AbstractWidget last = row.stream().max(Comparator.comparingInt(AbstractWidget::getRight)).orElseThrow();
            icon.setPosition(last.getRight() + ICON_SPACING, last.getY());
        }
        widgets.add(icon);
    }

}
