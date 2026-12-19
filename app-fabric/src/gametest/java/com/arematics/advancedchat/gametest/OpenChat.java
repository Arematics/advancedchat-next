package com.arematics.advancedchat.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;

/** Uses the open chat with the real mouse. Positions are GUI pixels. */
class OpenChat {

    private final ClientGameTestContext context;

    OpenChat(ClientGameTestContext context) {
        this.context = context;
    }

    void open() {
        context.getInput().pressKey(options -> options.keyChat);
        context.waitForScreen(ChatScreen.class);
        context.waitTick();
    }

    /** Also forgets what was typed. */
    void close() {
        context.runOnClient(mc -> {
            mc.gui.setScreen(null);
            mc.gui.hud.getChat().discardDraft();
        });
        context.waitTick();
    }

    void clickAt(int x, int y) {
        press(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    void rightClickAt(int x, int y) {
        press(x, y, InputConstants.MOUSE_BUTTON_RIGHT);
    }

    void moveTo(int x, int y) {
        double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        context.getInput().setCursorPos(x * scale, y * scale);
        context.waitTick();
    }

    String input() {
        return context.computeOnClient(mc -> mc.gui.screen().children().stream()
                .filter(EditBox.class::isInstance)
                .map(child -> ((EditBox) child).getValue())
                .findFirst().orElseThrow());
    }

    private void press(int x, int y, int button) {
        moveTo(x, y);
        context.getInput().pressMouse(button);
        context.waitTick();
    }

}
