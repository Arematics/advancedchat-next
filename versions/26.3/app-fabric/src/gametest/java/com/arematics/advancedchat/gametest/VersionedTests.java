package com.arematics.advancedchat.gametest;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;

final class VersionedTests {

    private VersionedTests() {
    }

    static void drawChat(Minecraft minecraft) {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, new GuiRenderState(), 0, 0);
        minecraft.gui.hud.getChat().extractRenderState(
                graphics, minecraft.font, 0, 0, 0, DisplayMode.FOREGROUND, false
        );
    }

    static void drawAlways(Consumer<GuiGraphicsExtractor> drawing) {
        Identifier id = Identifier.fromNamespaceAndPath("advancedchat-gametest", "canvas");
        HudElementRegistry.addLast(id, (graphics, delta) -> drawing.accept(graphics));
    }

    static boolean isVisible(AbstractWidget widget) {
        return widget.visible;
    }

}
