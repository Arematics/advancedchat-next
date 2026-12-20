package com.arematics.advancedchat.gametest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Presses the real keys while no screen is open. */
class HotkeyCheck {

    private static final Map<String, Integer> ASSIGNED = Map.of(
            "last_message", InputConstants.KEY_UP,
            "unread_tab", InputConstants.KEY_DOWN,
            "previous_tab", InputConstants.KEY_LEFT,
            "next_tab", InputConstants.KEY_RIGHT
    );
    /** Nothing is assigned to these at first, so the check uses keys the game does not need. */
    private static final Map<String, Integer> UNASSIGNED = Map.of(
            "chat_moving", InputConstants.KEY_J,
            "always_visible", InputConstants.KEY_H,
            "next_profile", InputConstants.KEY_Y
    );

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OpenChat open;

    HotkeyCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.open = new OpenChat(context);
    }

    void run() {
        context.setScreen(() -> null);
        ASSIGNED.forEach((name, code) -> Checks.equal("key for " + name, keyboard(code), keyOf(name)));
        boolean free = UNASSIGNED.keySet().stream().allMatch(name -> key(name).isUnbound());
        Checks.check("the other keys are free at first", free && key("settings").isUnbound());
        Checks.check("no key is used twice", ASSIGNED.keySet().stream().noneMatch(this::isShared));
        assign(true);
        checkLastMessage();
        checkMoving();
        checkTabs();
        checkVisibility();
        checkProfiles();
        assign(false);
    }

    private void checkLastMessage() {
        context.runOnClient(mc -> mc.gui.hud.getChat().addRecentChat("/time query day"));
        press("last_message");
        context.waitForScreen(ChatScreen.class);
        Checks.equal("the last message is there again", "/time query day", open.input());
        open.close();
    }

    private void checkMoving() {
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTick();
        press("chat_moving");
        context.waitForScreen(ChatScreen.class);
        context.getInput().releaseKey(options -> options.keyUp);
        context.waitTick();
        Vec3 start = context.computeOnClient(mc -> mc.player.position());
        context.waitFor(mc -> mc.player.position().distanceTo(start) > 1);
        Checks.passed("the player keeps moving while the chat is open");
        open.close();
        context.waitFor(mc -> !mc.options.keyUp.isDown());
        Checks.passed("and stops when it is closed");
    }

    private void checkTabs() {
        Layout before = context.computeOnClient(mc -> chat.layout().layout());
        ChatTab trade = new ChatTab("trade", "Trade", TabMatch.CONTAINS, "sell", "", false, List.of());
        context.runOnClient(mc -> {
            chat.layout().setLayout(Layout.of(ChatTab.create("")).add(trade, 0));
            chat.layout().showNeighbor(1);
            chat.layout().showNeighbor(1);
        });
        boolean shown = isShown("trade");
        press("next_tab");
        Checks.check("next tab", isShown("trade") != shown);
        press("previous_tab");
        Checks.check("previous tab", isShown("trade") == shown);
        if (shown) press("next_tab");

        context.runOnClient(mc -> mc.gui.hud.getChat().addServerSystemMessage(Component.literal("I sell wood")));
        press("unread_tab");
        Checks.check("the unread tab", isShown("trade"));
        context.takeScreenshot("hotkey-tab");

        context.getInput().pressKey(options -> options.keyToggleGui);
        context.waitTick();
        Checks.check("F1 hides the HUD", context.computeOnClient(mc -> mc.gui.hud.isHidden()));
        context.takeScreenshot("hotkey-hidden");
        context.getInput().pressKey(options -> options.keyToggleGui);
        context.waitTick();
        context.runOnClient(mc -> chat.layout().setLayout(before));
    }

    private void checkVisibility() {
        press("always_visible");
        Checks.check("messages stay", alwaysVisible());
        press("always_visible");
        Checks.check("and fade again", !alwaysVisible());
    }

    private void checkProfiles() {
        press("next_profile");
        context.takeScreenshot("hotkey-no-favorites");
        context.runOnClient(mc -> {
            chat.profiles().create("Favorite");
            chat.profiles().toggleFavorite(chat.profiles().active());
            chat.profiles().select(chat.profiles().all().getFirst());
        });
        press("next_profile");
        Checks.equal("next favorite", "Favorite",
                     context.computeOnClient(mc -> chat.profiles().active().name()));
        context.runOnClient(mc -> chat.profiles().delete());
    }

    private boolean isShown(String tab) {
        return context.computeOnClient(mc -> chat.layout().layout().windows().getFirst().active().equals(tab));
    }

    private boolean alwaysVisible() {
        return context.computeOnClient(mc -> chat.settings().get(ChatSettings.ALWAYS_VISIBLE));
    }

    private void press(String name) {
        KeyMapping key = key(name);
        context.getInput().pressKey(key);
        context.waitTick();
    }

    private KeyMapping key(String name) {
        return context.computeOnClient(mc -> Arrays.stream(mc.options.keyMappings)
                .filter(key -> key.getName().equals("key.advancedchat-next." + name))
                .findFirst().orElseThrow());
    }

    /** Only the keys that are free at first. */
    private void assign(boolean assigned) {
        UNASSIGNED.forEach((name, code) -> {
            KeyMapping key = key(name);
            context.runOnClient(mc -> key.setKey(assigned ? keyboard(code) : InputConstants.UNKNOWN));
        });
        context.runOnClient(mc -> KeyMapping.resetMapping());
    }

    private boolean isShared(String name) {
        KeyMapping own = key(name);
        return context.computeOnClient(mc -> Arrays.stream(mc.options.keyMappings)
                .anyMatch(other -> other != own && other.same(own)));
    }

    private InputConstants.Key keyOf(String name) {
        return KeyMappingHelper.getBoundKeyOf(key(name));
    }

    private static InputConstants.Key keyboard(int code) {
        return InputConstants.Type.KEYBOARD.getOrCreate(code);
    }

}
