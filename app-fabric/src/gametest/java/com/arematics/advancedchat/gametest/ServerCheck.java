package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.app.ServerChannel;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;

/** Sends what a server would send through the real connection to the server inside the client. */
class ServerCheck {

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;

    ServerCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run() {
        checkOffer();
        checkOwnChanges();
        checkUpdate();
        checkTheme();
        checkReset();
        checkDelete();
        checkProfiles();
    }

    /** Sends the example setup. */
    void offer() {
        send(config("1", "HH:mm"));
    }

    private void checkOffer() {
        Map<String, String> before = ownSettings();
        context.setScreen(() -> null);
        offer();
        pointer.waitFor("accept");
        context.takeScreenshot("server-offer");
        context.getInput().resizeWindow(1600, 900);
        context.waitTicks(2);
        context.takeScreenshot("server-offer-large");
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(2);
        Checks.check("nothing is used before accepting", !setting());

        pointer.click("accept");
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.check("examples never get into the chat", context.computeOnClient(mc ->
                chat.history().messages().stream()
                        .noneMatch(message -> message.original().plain().contains("market open"))));
        Checks.check("settings of the server are used", setting());
        Checks.check("tab of the server is there", hasTab("server:team:chat"));
        Checks.equal("own settings stay the same", before, ownSettings());
    }

    private void checkOwnChanges() {
        Map<String, String> before = ownSettings();
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:profile");
        pointer.click("page:time");
        pointer.waitFor("time.enabled");
        context.takeScreenshot("server-settings");
        pointer.click("time.enabled");
        Checks.check("a setting of the server can be changed", !setting());
        openSetup();
        pointer.waitFor("auto_update");
        Checks.equal("the change only counts here", Map.of("time.enabled", "false"),
                     context.computeOnClient(mc -> chat.profiles().profile().settings()));
        Checks.equal("own settings do not notice", before, ownSettings());
        pointer.click("auto_update");
        context.takeScreenshot("server-active");
        Checks.check("auto update can be turned off",
                     !context.computeOnClient(mc -> chat.profiles().profile().server().autoUpdate()));
        close();
    }

    private void checkUpdate() {
        send(config("2", "HH:mm:ss"));
        context.waitFor(mc -> chat.profiles().isUpdateAvailable());
        context.waitTicks(2);
        context.takeScreenshot("server-update-toast");
        Checks.equal("no update without asking", "HH:mm", timeFormat());

        context.runOnClient(mc -> chat.openServerConfig());
        pointer.waitFor("keep");
        context.takeScreenshot("server-update");
        pointer.click("auto_update");
        pointer.click("update");
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.equal("update is used", "HH:mm:ss", timeFormat());
        Checks.check("own change is kept", !setting());

        send(config("3", "[HH:mm]"));
        context.waitFor(mc -> !chat.profiles().isUpdateAvailable() && timeFormatNow().equals("[HH:mm]"));
        Checks.check("auto update replaces own changes", setting());
    }

    private void checkTheme() {
        UiTheme theme = context.computeOnClient(mc -> chat.theme());
        Checks.equal("color of the server is used", 0xFF28A0FF, theme.accent());
        Checks.check("accepting does not show the logo", theme.logo() == null);
        context.runOnClient(mc -> chat.openServerConfig());
        pointer.waitFor("logo");
        pointer.click("logo");
        context.takeScreenshot("server-logo-allowed");
        close();
        UiTheme withLogo = context.computeOnClient(mc -> chat.theme());
        Checks.check("logo is used after the player allows it", withLogo.logo() != null);

        context.setScreen(() -> null);
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            ChatComponent messages = mc.gui.hud.getChat();
            messages.addServerSystemMessage(Component.literal("[Team] Anna: Can somebody look at the market?"));
            messages.addServerSystemMessage(Component.literal("[Report] Ben: Somebody is spamming"));
        });
        context.getInput().pressKey(options -> options.keyChat);
        context.waitForScreen(ChatScreen.class);
        context.waitTick();
        Checks.equal("tabs of the server have their own window", List.of("server:team:chat", "server:team:help"),
                     context.computeOnClient(mc -> chat.layout().layout().windows().get(1).tabs()));
        context.takeScreenshot("server-theme-chat");
        context.setScreen(() -> null);

        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("look.server_theme");
        context.takeScreenshot("server-theme-settings");
        pointer.choose("profile:choice", 0);
        pointer.waitForNo("title:logo");
        context.takeScreenshot("server-theme-other-profile");
        pointer.choose("profile:choice", 1);
        pointer.waitFor("title:logo");
        Checks.passed("the logo belongs to the chosen profile");
        pointer.scrollTo("look.server_theme");
        pointer.click("look.server_theme");
        close();
        Checks.equal("the player can turn the look off", UiTheme.DEFAULT, context.computeOnClient(mc -> chat.theme()));
        context.runOnClient(mc -> {
            chat.settings().reset(Layer.USER, ChatSettings.SERVER_THEME);
            chat.openSettings();
        });
        pointer.waitFor("look.server_theme");
        close();
        Checks.equal("and on again", withLogo, context.computeOnClient(mc -> chat.theme()));
    }

    private void checkReset() {
        context.runOnClient(mc -> {
            chat.layout().add(ChatTab.create("Only here"));
            chat.openSettings();
        });
        pointer.waitFor("page:profile");
        pointer.click("page:profile");
        pointer.waitFor("profile:reset");
        pointer.scrollTo("profile:reset");
        pointer.click("profile:reset");
        context.waitTick();
        context.takeScreenshot("profile-reset");
        Checks.check("a reset asks first", hasTabNamed("Only here"));
        pointer.click("profile:reset");
        context.waitFor(mc -> !tabNamesNow().contains("Only here"));
        Checks.equal("only tabs of the server are left", List.of("", "Team", "Help requests"), tabNames());
        Checks.check("settings of the server are still used", setting());
        close();
    }

    private void checkDelete() {
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:profile");
        pointer.click("page:profile");
        pointer.waitFor("profile:delete");
        pointer.scrollTo("profile:delete");
        pointer.click("profile:delete");
        pointer.click("profile:delete");
        pointer.waitForNo("profile:delete");
        context.takeScreenshot("profile-offer");
        close();
        UiTheme theme = context.computeOnClient(mc -> chat.theme());
        Checks.check("everything is as before",
                     !setting() && !hasTab("server:team:chat") && theme.equals(UiTheme.DEFAULT));
        send("{\"type\":\"no_config\"}");
        context.waitFor(mc -> chat.profiles().latest() == null);
    }

    /** More than the list shows at once. */
    private void checkProfiles() {
        Map<String, String> before = ownSettings();
        List<String> tabs = tabNames();
        boolean time = setting();
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:profile");
        pointer.click("page:profile");
        for (int count = 2; count <= 8; count++) {
            int expected = count;
            pointer.waitFor("profile:create");
            pointer.click("profile:create");
            context.waitFor(mc -> chat.profiles().all().size() == expected);
            context.waitTick();
        }
        pointer.scrollTo("profile:name");
        pointer.click("profile:name");
        // Right after another click this one is a double click, which selects a word
        context.getInput().pressKey(InputConstants.KEY_END);
        context.getInput().typeChars(" for work");
        context.waitTick();
        context.takeScreenshot("profile-new");
        Checks.equal("a profile can be renamed", "Profile 8 for work", activeName());

        pointer.click("page:time");
        pointer.waitFor("time.enabled");
        pointer.click("time.enabled");
        context.runOnClient(mc -> chat.layout().add(ChatTab.create("Only here")));
        Checks.equal("settings count in this profile", !time, setting());
        pointer.choose("profile:choice", 0);
        context.waitFor(mc -> chat.profiles().active().isStandard());
        Checks.equal("but in no other one", before, ownSettings());
        Checks.equal("with its own tabs", tabs, tabNames());
        Checks.equal("and its own values", time, setting());
        pointer.choose("profile:choice", 7);
        context.waitFor(mc -> !chat.profiles().active().isStandard());
        Checks.check("a long list scrolls to the last one", hasTabNamed("Only here") && setting() != time);

        pointer.open("profile:choice");
        pointer.scrollTo("profile:favorite:Profile 8 for work");
        pointer.click("profile:favorite:Profile 8 for work");
        context.waitFor(mc -> chat.profiles().isFavorite(chat.profiles().active()));
        context.takeScreenshot("profile-favorite");
        pointer.click("search");
        pointer.waitForNo("profile:favorite:Profile 8 for work");
        pointer.choose("profile:choice", 1);
        context.waitFor(mc -> chat.profiles().active().isStandard());
        pointer.choose("profile:choice", 0);
        Checks.equal("a favorite is the first one", "Profile 8 for work", activeName());

        pointer.click("page:profile");
        for (int left = 7; left >= 1; left--) {
            int expected = left;
            pointer.waitFor("profile:delete");
            pointer.scrollTo("profile:delete");
            pointer.click("profile:delete");
            pointer.scrollTo("profile:delete");
            pointer.click("profile:delete");
            context.waitFor(mc -> chat.profiles().all().size() == expected);
            context.waitTick();
            if (left > 1) pointer.choose("profile:choice", 1);
        }
        Checks.equal("deleting leads back to the first one", tabs, tabNames());
        close();
    }

    private void openSetup() {
        pointer.click("page:profile");
        pointer.waitFor("profile:server");
        context.takeScreenshot("profile-server");
        pointer.click("profile:server");
    }

    private String activeName() {
        return context.computeOnClient(mc -> chat.profiles().active().name());
    }

    private boolean hasTabNamed(String name) {
        return tabNames().contains(name);
    }

    private List<String> tabNames() {
        return context.computeOnClient(mc -> tabNamesNow());
    }

    private List<String> tabNamesNow() {
        return chat.layout().layout().tabs().stream().map(ChatTab::name).toList();
    }

    private void send(String json) {
        Minecraft minecraft = context.computeOnClient(mc -> mc);
        IntegratedServer server = Objects.requireNonNull(minecraft.getSingleplayerServer());
        server.execute(() -> ServerPlayNetworking.send(
                server.getPlayerList().getPlayers().getFirst(), new ServerChannel.Message(json)
        ));
    }

    private void close() {
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTick();
        context.setScreen(() -> null);
    }

    private Map<String, String> ownSettings() {
        return context.computeOnClient(mc -> chat.profiles().all().getFirst().settings());
    }

    private boolean setting() {
        return context.computeOnClient(mc -> chat.settings().get(ChatSettings.TIME_ENABLED));
    }

    private String timeFormat() {
        return context.computeOnClient(mc -> timeFormatNow());
    }

    private String timeFormatNow() {
        return chat.settings().get(ChatSettings.TIME_FORMAT);
    }

    private boolean hasTab(String id) {
        return context.computeOnClient(mc -> chat.layout().layout().tab(id) != null);
    }

    private static String config(String revision, String format) {
        return """
                {"type":"config","id":"team","revision":"%s","name":"Team setup","theme":%s,
                "description":"Everything the team needs to keep an eye on the chat.",
                "settings":{"time.enabled":true,"time.format":"%s","look.visible_seconds":20},
                "tabs":[{"id":"chat","name":"Team","match":"contains","text":"[Team]"},
                {"id":"help","name":"Help requests","match":"contains","text":"[Help]"}],
                "windows":[{"width":48,"height":45},{"tabs":["chat","help"],"width":38,"height":30}],
                "filters":[{"name":"Reports","condition":{"text":"[Report]"},"action":{"color":"#FF5555","notice":"toast"}}]}
                """.formatted(revision, theme(), format);
    }

    private static JsonObject theme() {
        JsonObject theme = new JsonObject();
        theme.addProperty("accent", "#28A0FF");
        theme.addProperty("background", "#101A2C");
        theme.addProperty("logo", Base64.getEncoder().encodeToString(logo()));
        return theme;
    }

    private static byte[] logo() {
        try (InputStream stream = Objects.requireNonNull(ServerCheck.class.getResourceAsStream("/logo.png"))) {
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
