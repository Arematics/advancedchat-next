package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Objects;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.profile.Profile;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

/** Chooses servers for profiles out of the real server list of the game. */
class ProfileServersCheck {

    private static final String FIRST = "play.example.org";
    private static final String SECOND = "build.example.org:25570";
    private static final int SERVERS = 8;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;

    ProfileServersCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run() {
        context.setScreen(() -> null);
        context.runOnClient(ProfileServersCheck::saveServers);
        Profile standard = context.computeOnClient(mc -> chat.profiles().active());

        context.runOnClient(mc -> chat.profiles().create("Work"));
        open();
        context.takeScreenshot("servers-list");
        boolean canChangeHere = context.computeOnClient(mc -> pointer.find("server:") != null);
        Checks.check("the current server has no switch", !canChangeHere);
        toggle(FIRST);
        Checks.equal("a chosen server uses the profile", "Work", usedOn(FIRST));
        toggle(SECOND);
        context.takeScreenshot("servers-chosen");
        close();

        context.runOnClient(mc -> chat.profiles().create("Play"));
        open();
        context.takeScreenshot("servers-taken");
        toggle(FIRST);
        Checks.equal("choosing it again takes it over", "Play", usedOn(FIRST));
        Checks.equal("others stay", "Work", usedOn(SECOND));
        toggle(FIRST);
        Checks.equal("giving it up leads to the standard", "", usedOn(FIRST));
        toggle(FIRST);
        pointer.scrollTo("server:" + last());
        context.takeScreenshot("servers-end");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("profile:servers");
        context.waitTick();
        context.takeScreenshot("servers-page");
        pointer.scrollTo("profile:duplicate");
        pointer.click("profile:duplicate");
        context.waitFor(mc -> chat.profiles().active().name().equals("Copy of Play"));
        context.waitTick();
        context.takeScreenshot("profile-copy");
        Checks.equal("a copy leaves the servers to the original", "Play", usedOn(FIRST));
        context.runOnClient(mc -> {
            chat.profiles().delete();
            chat.profiles().select(chat.profiles().all().getLast());
        });
        close();

        switchLanguage("de_de");
        open();
        context.takeScreenshot("servers-german");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("profile:servers");
        context.takeScreenshot("servers-german-page");
        close();
        switchLanguage("en_us");

        context.runOnClient(mc -> {
            chat.profiles().delete();
            chat.profiles().select(chat.profiles().all().getLast());
            chat.profiles().delete();
            removeServers(mc);
        });
        Checks.equal("without the profiles everything is as before", standard,
                     context.computeOnClient(mc -> chat.profiles().usedOn(SECOND)));
    }

    private void open() {
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:profile");
        pointer.click("page:profile");
        pointer.waitFor("profile:servers");
        pointer.click("profile:servers");
        pointer.waitFor("server:" + FIRST);
    }

    private void close() {
        context.setScreen(() -> null);
    }

    private void toggle(String address) {
        pointer.scrollTo("server:" + address);
        pointer.click("server:" + address);
        context.waitTick();
    }

    private String usedOn(String address) {
        return context.computeOnClient(mc -> chat.profiles().usedOn(address).name());
    }

    private void switchLanguage(String code) {
        var reload = context.computeOnClient(mc -> {
            mc.getLanguageManager().setSelected(code);
            return mc.reloadResourcePacks();
        });
        context.waitFor(mc -> reload.isDone() && mc.gui.overlay() == null);
    }

    private static String last() {
        return "server" + (SERVERS - 1) + ".example.org";
    }

    private static void saveServers(Minecraft minecraft) {
        ServerList servers = new ServerList(minecraft);
        servers.load();
        add(servers, "Example Network", FIRST, true);
        add(servers, "§6Build §eServer", SECOND, true);
        for (int index = 2; index < SERVERS; index++) {
            add(servers, "Server " + index, "server" + index + ".example.org", index % 2 == 0);
        }
        servers.save();
    }

    private static void add(ServerList servers, String name, String address, boolean hasIcon) {
        ServerData server = new ServerData(name, address, ServerData.Type.OTHER);
        if (hasIcon) server.setIconBytes(icon());
        servers.add(server, false);
    }

    private static void removeServers(Minecraft minecraft) {
        ServerList servers = new ServerList(minecraft);
        servers.load();
        while (servers.size() > 0) servers.remove(servers.get(0));
        servers.save();
    }

    private static byte[] icon() {
        String name = "/server-icon.png";
        try (InputStream stream = Objects.requireNonNull(ProfileServersCheck.class.getResourceAsStream(name))) {
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
