package com.arematics.advancedchat.gametest;

import java.util.Map;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.config.Layer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/** Plays through everything with the plugin on a real Paper server, see scripts/paper-test.sh. */
class PaperCheck {

    private static final String PLAYER_TAB = "server:player:players";
    private static final String TEAM_TAB = "server:team:team";

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final String address;

    PaperCheck(ClientGameTestContext context, AdvancedChat chat, String address) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
        this.address = address;
    }

    void run() {
        connect();
        pointer.waitFor("accept");
        context.takeScreenshot("paper-offer");
        Checks.equal("everybody gets the setup for players", "player", offered());
        pointer.click("accept");
        waitForScreenToClose();
        Checks.check("setup is used", context.computeOnClient(mc -> hasTab(PLAYER_TAB) && isTimeShown()));

        command("chattest edit config.yml #FFAA00 #28A0FF");
        command("chattest edit configs/player.yml Players Everybody");
        context.waitFor(mc -> chat.layout().layout().tab(PLAYER_TAB).name().equals("Everybody"));
        Checks.passed("auto update arrives after a reload");
        command("chattest edit config.yml logo:.\"\" logo:.\"logo.png\"");
        context.waitFor(mc -> chat.serverConfigs().latest().theme().logo() != null);
        Checks.check("a new logo stays hidden", context.computeOnClient(mc -> chat.theme().logo() == null));
        context.runOnClient(mc -> chat.openServerConfig());
        pointer.waitFor("logo");
        pointer.click("logo");
        context.setScreen(() -> null);
        Checks.check("until the player allows it", context.computeOnClient(mc -> chat.theme().logo() != null));
        Checks.equal("new look arrives as well", 0xFF28A0FF, context.computeOnClient(mc -> chat.theme().accent()));

        command("chattest team");
        context.waitFor(mc -> offeredNow().equals("team"));
        Checks.check("the old setup is gone", context.computeOnClient(mc -> !hasTab(PLAYER_TAB) && !isTimeShown()));
        context.runOnClient(mc -> chat.openServerConfig());
        pointer.waitFor("accept");
        pointer.click("auto_update");
        pointer.click("logo");
        pointer.click("accept");
        waitForScreenToClose();
        Checks.check("team setup is used", context.computeOnClient(mc -> hasTab(TEAM_TAB)));
        Checks.equal("the team has an own color", 0xFFFF5555, context.computeOnClient(mc -> chat.theme().accent()));
        Checks.check("and the logo of the server", context.computeOnClient(mc -> chat.theme().logo() != null));

        command("chattest edit configs/team.yml HH:mm HH:mm:ss");
        context.waitFor(mc -> chat.serverConfigs().isUpdateAvailable());
        context.runOnClient(mc -> chat.openServerConfig());
        pointer.waitFor("update");
        context.takeScreenshot("paper-update");
        pointer.click("update");
        waitForScreenToClose();
        Checks.equal("update is used", "HH:mm:ss",
                     context.computeOnClient(mc -> chat.settings().get(ChatSettings.TIME_FORMAT)));

        command("chattest edit configs/team.yml contains nonsense");
        waitForMessage("Nothing was changed");
        Checks.equal("a broken file changes nothing", "team", offered());

        checkReconnect();
    }

    private void checkReconnect() {
        command("chattest choose team");
        waitForMessage("chosen team");
        disconnect();
        Checks.check("own chat is back", context.computeOnClient(mc -> !hasTab(TEAM_TAB) && !isTimeShown()));
        Checks.equal("own settings were never changed", Map.of(),
                     context.computeOnClient(mc -> chat.settings().values(Layer.USER)));

        connect();
        Checks.equal("a plugin can choose instead of the permission", "team", offered());
        Checks.check("setup is used again", context.computeOnClient(mc -> hasTab(TEAM_TAB)));
        // A question would come as soon as the world is there
        waitForScreenToClose();
        context.waitTicks(5);
        Checks.check("nothing is asked again", context.computeOnClient(mc -> mc.gui.screen() == null));

        command("chattest choose player");
        context.waitFor(mc -> offeredNow().equals("player") && hasTab(PLAYER_TAB) && !hasTab(TEAM_TAB));
        Checks.passed("the decision about the other setup is remembered");
        disconnect();
        context.setScreen(TitleScreen::new);
    }

    private void connect() {
        context.runOnClient(mc -> ConnectScreen.startConnecting(
                new TitleScreen(), mc, ServerAddress.parseString(address),
                new ServerData("Paper", address, ServerData.Type.OTHER), false, null
        ));
        context.waitFor(mc -> mc.player != null && chat.serverConfigs().latest() != null);
    }

    private void disconnect() {
        context.runOnClient(mc -> mc.disconnectFromWorld(Component.literal("test")));
        context.waitFor(mc -> mc.level == null);
        context.waitFor(mc -> chat.serverConfigs().latest() == null);
    }

    private void command(String command) {
        context.runOnClient(mc -> mc.player.connection.sendCommand(command));
    }

    private void waitForMessage(String text) {
        context.waitFor(mc -> chat.history().messages().stream()
                .anyMatch(message -> message.original().plain().contains(text)));
    }

    private void waitForScreenToClose() {
        context.waitFor(mc -> mc.gui.screen() == null);
    }

    private String offered() {
        return context.computeOnClient(mc -> offeredNow());
    }

    private String offeredNow() {
        return chat.serverConfigs().latest().id();
    }

    private boolean hasTab(String id) {
        return chat.layout().layout().tab(id) != null;
    }

    private boolean isTimeShown() {
        return chat.settings().get(ChatSettings.TIME_ENABLED);
    }

}
