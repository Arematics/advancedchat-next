package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.app.ServerChannel;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.config.Layer;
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
        checkDecline();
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
        Checks.check("nothing is used before accepting", !setting());

        pointer.click("accept");
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.check("settings of the server are used", setting());
        Checks.check("tab of the server is there", hasTab("server:team:chat"));
        Checks.equal("own settings stay the same", before, ownSettings());
    }

    private void checkOwnChanges() {
        Map<String, String> before = ownSettings();
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("link:server");
        pointer.click("page:time");
        pointer.waitFor("time.enabled");
        context.takeScreenshot("server-settings");
        pointer.click("time.enabled");
        Checks.check("a setting of the server can be changed", !setting());
        pointer.click("link:server");
        pointer.waitFor("auto_update");
        Checks.equal("the change only counts here", Map.of("time.enabled", "false"),
                     context.computeOnClient(mc -> chat.serverConfigs().profile().changes()));
        Checks.equal("own settings do not notice", before, ownSettings());
        pointer.click("auto_update");
        context.takeScreenshot("server-active");
        Checks.check("auto update can be turned off",
                     !context.computeOnClient(mc -> chat.serverConfigs().profile().autoUpdate()));
        close();
    }

    private void checkUpdate() {
        send(config("2", "HH:mm:ss"));
        context.waitFor(mc -> chat.serverConfigs().isUpdateAvailable());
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
        context.waitFor(mc -> !chat.serverConfigs().isUpdateAvailable() && timeFormatNow().equals("[HH:mm]"));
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
        context.takeScreenshot("server-theme-chat");
        context.setScreen(() -> null);

        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("look.server_theme");
        context.takeScreenshot("server-theme-settings");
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

    private void checkDecline() {
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("link:server");
        pointer.click("page:time");
        pointer.waitFor("time.enabled");
        pointer.click("link:server");
        pointer.waitFor("remove");
        pointer.click("remove");
        pointer.waitFor("time.enabled");
        context.takeScreenshot("server-removed");
        close();
        UiTheme theme = context.computeOnClient(mc -> chat.theme());
        Checks.check("everything is as before",
                     !setting() && !hasTab("server:team:chat") && theme.equals(UiTheme.DEFAULT));
        send("{\"type\":\"no_config\"}");
        context.waitFor(mc -> chat.serverConfigs().latest() == null);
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
        return context.computeOnClient(mc -> chat.settings().values(Layer.USER));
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
