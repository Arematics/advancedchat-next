package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * Plays with the plugins of this version on real servers. The mod can be an older release, so this only uses its screens
 * and reads its files, whose names and content never change.
 */
class RealServersTest {

    private static final int MAX_SECONDS = 60;
    private static final String PAPER_FILES = "plugins/AdvancedChatNext/";
    private static final String VELOCITY_FILES = "plugins/advancedchat-next/";

    private final ClientGameTestContext context;
    private final OwoPointer pointer;
    private final Path files = Path.of(System.getProperty("advancedchat.test.servers"));
    private final Path folder = FabricLoader.getInstance().getGameDir().resolve("servers");
    private final Path profiles = FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next/profiles.json");
    private final String player;
    private int marks;

    RealServersTest(ClientGameTestContext context) {
        this.context = context;
        this.pointer = new OwoPointer(context);
        this.player = context.computeOnClient(mc -> mc.getUser().getName());
    }

    void run() {
        Path first = folder.resolve("first");
        Path proxy = folder.resolve("velocity");
        RealServer.copy(plugin("paper"), first.resolve("plugins/AdvancedChatNext.jar"));
        RealServer.copy(plugin("velocity"), proxy.resolve("plugins/AdvancedChatNext.jar"));
        try (RealServer paper = RealServer.paper("first", files, first)) {
            paper.waitFor("Done (");
            checkPaper(paper);
            try (RealServer second = RealServer.paper("second", files, folder.resolve("second"));
                 RealServer velocity = RealServer.velocity(files, proxy, paper, second)) {
                second.waitFor("Done (");
                velocity.waitFor("Done (");
                checkVelocity(velocity, paper, second);
            }
        }
        Checks.finished();
    }

    private void checkPaper(RealServer paper) {
        writeFullSetup(paper, PAPER_FILES);
        reload(paper);
        connect(paper);
        accept("paper-offer");
        Checks.equal("the example for players arrives", Set.of("server:player:players"), tabs("player"));

        paper.write(PAPER_FILES + "configs/player.yml", simpleSetup("changed"));
        reload(paper);
        await("an update arrives", mc -> tabsNow("player").equals(Set.of("server:player:changed")));

        paper.command("op " + player);
        paper.command("acs refresh " + player);
        await("another permission leads to another setup", mc -> "team".equals(offeredNow(paper)));
        checkNotAsked("no question while playing");
        disconnect();
        connect(paper);
        accept("paper-offer-team");
        checkFullSetup();

        disconnect();
        connect(paper);
        mark(paper);
        checkNotAsked("nothing is asked again");
        disconnect();
    }

    private void checkVelocity(RealServer velocity, RealServer first, RealServer second) {
        velocity.write(VELOCITY_FILES + "configs/player.yml", simpleSetup("network"));
        reload(velocity);
        connect(velocity);
        accept("velocity-offer");
        Checks.check("only the setup of the proxy arrives", tabs("player").contains("server:player:network"));
        String warning = "A server behind this proxy has the plugin as well";
        await("the proxy warns about the plugin behind it", mc -> velocity.hasSaid(warning));

        context.runOnClient(mc -> mc.player.connection.sendCommand("server second"));
        await("the player changes the server", mc -> second.hasSaid(player + " joined the game"));
        mark(second);
        checkNotAsked("changing the server asks nothing");

        velocity.write(VELOCITY_FILES + "configs/player.yml", simpleSetup("everywhere"));
        reload(velocity);
        await("an update arrives on every server", mc -> tabsNow("player").contains("server:player:everywhere"));
        velocity.command("acs status", player + ": player");
        disconnect();
    }

    /** The setup with everything this version knows, and a logo. */
    private void writeFullSetup(RealServer server, String place) {
        JsonObject setup = read(Path.of(System.getProperty("advancedchat.test.setup"))).getAsJsonObject();
        // A file names its picture, JSON is also valid YAML
        setup.getAsJsonObject("theme").addProperty("logo", "logo.png");
        server.write(place + "configs/team.yml", setup.toString());
        Path logo = FabricLoader.getInstance().getModContainer("advancedchat-gametest").orElseThrow()
                .findPath("logo.png").orElseThrow();
        RealServer.copy(logo, folder.resolve("first").resolve(place + "logo.png"));
    }

    private static String simpleSetup(String tab) {
        return """
                name: "Simple"
                tabs:
                  - id: %s
                    name: "Tab"
                    match: players
                """.formatted(tab);
    }

    /** Everything the version of the mod has to understand, this is what its own plugin could send. */
    private void checkFullSetup() {
        JsonObject expected = read(Path.of(System.getProperty("advancedchat.test.expected"))).getAsJsonObject();
        JsonObject stored = context.computeOnClient(mc -> configNow("team"));
        Checks.contains("tabs", values(expected, "tabs", "name"), values(stored, "tabs", "name"));
        Checks.contains("filters", values(expected, "filters", "name"), values(stored, "filters", "name"));
        Checks.equal("windows", expected.getAsJsonArray("windows").size(), stored.getAsJsonArray("windows").size());
        JsonObject settings = stored.getAsJsonObject("settings");
        expected.getAsJsonObject("settings").asMap().forEach((key, value) ->
                Checks.equal("setting " + key, value, settings.get(key)));
        Checks.check("logo", stored.getAsJsonObject("theme").has("logo"));
    }

    private void accept(String screenshot) {
        await("a setup is offered", mc -> mc.gui.screen() instanceof BaseOwoScreen<?> && pointer.find("accept") != null);
        context.takeScreenshot(screenshot);
        pointer.click("accept");
        await("the setup is accepted", mc -> mc.gui.screen() == null);
    }

    /** The mod asks as soon as the world is visible. */
    private void checkNotAsked(String name) {
        await("the world is visible", mc -> mc.gui.screen() == null || mc.gui.screen() instanceof BaseOwoScreen<?>);
        context.waitTick();
        Checks.check(name, context.computeOnClient(mc -> mc.gui.screen() == null));
    }

    private void reload(RealServer server) {
        server.command("acs reload", "Reloaded");
    }

    private void connect(RealServer server) {
        String address = server.address();
        context.runOnClient(mc -> ConnectScreen.startConnecting(
                new TitleScreen(), mc, ServerAddress.parseString(address),
                new ServerData("Test", address, ServerData.Type.OTHER), false, null
        ));
        await("joined", mc -> mc.player != null);
    }

    private void disconnect() {
        context.runOnClient(mc -> mc.disconnectFromWorld(Component.literal("test")));
        await("left", mc -> mc.level == null);
        context.setScreen(TitleScreen::new);
    }

    /** Messages keep their order, so everything the server has sent before has arrived after this. */
    private void mark(RealServer server) {
        int level = ++marks;
        server.command("experience set " + player + " " + level + " levels");
        await("everything arrived", mc -> mc.player != null && mc.player.experienceLevel == level);
    }

    /** Real servers need real time, while the ticks of a test can be much faster. */
    private void await(String name, Predicate<Minecraft> condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(MAX_SECONDS);
        boolean passed = context.computeOnClient(condition::test);
        while (!passed && System.nanoTime() < end) {
            if (context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen)) break;
            context.waitTick();
            passed = context.computeOnClient(condition::test);
        }
        if (!passed) context.takeScreenshot("failed");
        Checks.check(name, passed);
    }

    private Set<String> tabs(String setup) {
        return context.computeOnClient(mc -> tabsNow(setup));
    }

    /** @return ids of the tabs of all profiles made from this setup */
    private Set<String> tabsNow(String setup) {
        Set<String> tabs = new TreeSet<>();
        for (JsonObject profile : profilesOf(setup)) {
            tabs.addAll(values(profile.getAsJsonObject("layout"), "tabs", "id"));
        }
        tabs.removeIf(id -> !id.startsWith("server:"));
        return tabs;
    }

    private String offeredNow(RealServer server) {
        JsonObject servers = profilesNow().getAsJsonObject("servers");
        return servers.getAsJsonObject(server.address()).get("offered").getAsString();
    }

    private JsonObject configNow(String setup) {
        return profilesOf(setup).getFirst().getAsJsonObject("server").getAsJsonObject("config");
    }

    private List<JsonObject> profilesOf(String setup) {
        return profilesNow().getAsJsonArray("profiles").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .filter(profile -> profile.has("server"))
                .filter(profile -> setup.equals(
                        profile.getAsJsonObject("server").getAsJsonObject("config").get("id").getAsString()
                ))
                .toList();
    }

    /** Runs in the thread of the game, which also writes the file. */
    private JsonObject profilesNow() {
        return read(profiles).getAsJsonObject().getAsJsonObject("profiles");
    }

    private static Set<String> values(JsonObject json, String list, String key) {
        Set<String> values = new TreeSet<>();
        JsonArray entries = json.getAsJsonArray(list);
        entries.forEach(entry -> values.add(entry.getAsJsonObject().get(key).getAsString()));
        return values;
    }

    private static Path plugin(String loader) {
        return Path.of(System.getProperty("advancedchat.test.plugin." + loader));
    }

    private static JsonElement read(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
