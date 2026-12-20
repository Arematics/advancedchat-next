package com.arematics.advancedchat.gametest;

import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.input.Shortcode;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Types into the real chat input. */
class InputCheck {

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final OpenChat open;

    InputCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
        this.open = new OpenChat(context);
    }

    void run() {
        // The real mouse may be where the list opens and would select something in it
        context.getInput().setCursorPos(0, 0);
        checkShortcodes();
        checkCalculator();
        checkPlayers();
        checkColors();
        checkCommands();
        checkSwitches();
        checkEditor();
    }

    private void checkShortcodes() {
        type("I :he", "shortcodes");
        press(InputConstants.KEY_TAB);
        Checks.equal("shortcode from the list", "I ❤", open.input());
        open.close();

        type(":star: and :check:", null);
        Checks.equal("typed shortcodes are replaced", "★ and ✔", open.input());
        press(InputConstants.KEY_RETURN);
        context.waitFor(mc -> !chat.history().messages().isEmpty()
                              && chat.history().messages().getLast().original().plain().endsWith("★ and ✔"));
        Checks.passed("symbols can be sent");

        type(":", null);
        press(InputConstants.KEY_TAB);
        context.takeScreenshot("input-all-shortcodes");
        press(InputConstants.KEY_DOWN);
        press(InputConstants.KEY_TAB);
        Checks.equal("all shortcodes with the tab key", Shortcode.DEFAULTS.get(1).text(), open.input());
        open.close();
    }

    private void checkCalculator() {
        type("need 3*64=", "calculator");
        press(InputConstants.KEY_TAB);
        Checks.equal("calculator", "need 3*64=192", open.input());
        open.close();

        type("[(2+3)*4]", null);
        press(InputConstants.KEY_TAB);
        Checks.equal("calculator in brackets", "20", open.input());
        open.close();
    }

    private void checkPlayers() {
        String name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
        String start = name.substring(0, 3);
        type("hi @" + start.toLowerCase(), "player");
        press(InputConstants.KEY_TAB);
        Checks.equal("player after an at sign", "hi @" + name, open.input());
        open.close();

        type("hi " + start, null);
        // The first one only opens the list
        press(InputConstants.KEY_TAB);
        press(InputConstants.KEY_TAB);
        Checks.equal("names of the game still work", "hi " + name, open.input());
        open.close();
    }

    private void checkColors() {
        set(ChatSettings.COLOR_CODES, true);
        type("Hi &aBob &c&nred&r normal", "colors");
        Checks.equal("color codes stay in the text", "Hi &aBob &c&nred&r normal", open.input());
        open.close();
        set(ChatSettings.COLOR_CODES, false);
    }

    private void checkCommands() {
        type("/hel", null);
        press(InputConstants.KEY_TAB);
        Checks.equal("commands are completed by the game", "/help", open.input());
        open.close();

        type("/msg Someone :heart:", null);
        Checks.equal("shortcode in a private message", "/msg Someone ❤", open.input());
        open.close();
    }

    private void checkSwitches() {
        set(ChatSettings.SHORTCODES, false);
        set(ChatSettings.CALCULATOR, false);
        type(":star: 1+1=", null);
        press(InputConstants.KEY_TAB);
        Checks.equal("help can be turned off", ":star: 1+1=", open.input());
        open.close();
        set(ChatSettings.SHORTCODES, true);
        set(ChatSettings.CALCULATOR, true);
    }

    private void checkEditor() {
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:input");
        pointer.click("page:input");
        pointer.waitFor("input.calculator");
        context.takeScreenshot("input-settings");
        pointer.scrollTo("link:shortcodes");
        pointer.click("link:shortcodes");
        pointer.waitFor("new");
        pointer.click("new");
        String row = Integer.toString(Shortcode.DEFAULTS.size());
        pointer.waitFor("name:" + row);
        pointer.click("name:" + row);
        context.getInput().typeChars("gg");
        pointer.click("text:" + row);
        context.getInput().typeChars("Good game!");
        context.waitTick();
        context.takeScreenshot("input-shortcode-editor");
        press(InputConstants.KEY_ESCAPE);
        pointer.waitFor("link:shortcodes");
        press(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);

        type(":gg:", null);
        Checks.equal("own shortcode", "Good game!", open.input());
        open.close();
        context.runOnClient(mc -> chat.shortcodes().set(Shortcode.DEFAULTS));
    }

    private void type(String text, String screenshot) {
        open.open();
        // The game selects the suggestion below the mouse, which can still be where the last check has clicked
        open.moveTo(0, 0);
        context.getInput().typeChars(text);
        context.waitTick();
        if (screenshot != null) context.takeScreenshot("input-" + screenshot);
    }

    private void press(int key) {
        context.getInput().pressKey(key);
        context.waitTick();
    }

    private void set(Setting<Boolean> setting, boolean value) {
        context.runOnClient(mc -> chat.settings().set(Layer.USER, setting, Boolean.toString(value)));
    }

}
