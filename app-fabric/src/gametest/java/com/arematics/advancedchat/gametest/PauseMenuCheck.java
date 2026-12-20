package com.arematics.advancedchat.gametest;

import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;

/** Opens the settings from the menu behind the escape key. */
class PauseMenuCheck {

    private final ClientGameTestContext context;
    private final OwoPointer pointer;
    private final OpenChat mouse;

    PauseMenuCheck(ClientGameTestContext context) {
        this.context = context;
        this.pointer = new OwoPointer(context);
        this.mouse = new OpenChat(context);
    }

    void run() {
        context.setScreen(() -> null);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(PauseScreen.class);
        context.waitTick();
        checkPlace("");
        context.runOnClient(mc -> mc.gui.screen().resize(
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()
        ));
        checkPlace(" after a resize");
        int[] center = context.computeOnClient(mc -> {
            AbstractWidget button = button(mc);
            return new int[]{button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2};
        });
        mouse.moveTo(0, 0);
        context.takeScreenshot("pause-menu");
        mouse.moveTo(center[0], center[1]);
        context.takeScreenshot("pause-menu-pointed");
        mouse.clickAt(center[0], center[1]);
        pointer.waitFor("page:input");
        Checks.passed("the settings open from the menu of the game");

        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(PauseScreen.class);
        Checks.passed("and lead back to it");
        context.setScreen(() -> null);
    }

    private void checkPlace(String when) {
        Checks.check("one button that covers no other one" + when, context.computeOnClient(mc -> {
            AbstractWidget button = button(mc);
            return widgets(mc).stream().noneMatch(other -> other != button && other.visible && covers(button, other));
        }));
    }

    private static AbstractWidget button(Minecraft minecraft) {
        return widgets(minecraft).stream()
                .filter(widget -> widget.getMessage().getString().startsWith("AdvancedChat"))
                .findFirst().orElseThrow();
    }

    private static List<AbstractWidget> widgets(Minecraft minecraft) {
        return Screens.getWidgets(minecraft.gui.screen());
    }

    private static boolean covers(AbstractWidget one, AbstractWidget other) {
        return one.getX() < other.getRight() && other.getX() < one.getRight()
               && one.getY() < other.getBottom() && other.getY() < one.getBottom();
    }

}
