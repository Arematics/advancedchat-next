package com.arematics.advancedchat.gametest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.stream.Stream;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterAction;
import com.arematics.advancedchat.core.filter.FilterCondition;
import com.arematics.advancedchat.core.filter.FilterMatch;
import com.arematics.advancedchat.core.filter.FilterSource;
import com.arematics.advancedchat.core.filter.Notice;
import com.arematics.advancedchat.core.filter.Replacement;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.arematics.advancedchat.core.layout.WindowState;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Takes the pictures of the README. They show the real mod, see scripts/pictures.sh. */
class Showcase {

    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final int GUI_SCALE = 3;
    private static final String SEED = "advancedchat";

    private static final int VIEW_DISTANCE = 12;
    private static final int VIEW_RADIUS = 9;

    private static final int FRIENDS = 1;
    private static final int MARKET = 3;

    private static final int GRAY = 0xAAAAAA;
    private static final int GOLD = 0xFFAA00;
    private static final int GREEN = 0x55FF55;
    private static final int RED = 0xFF5555;
    private static final int BLUE = 0x55FFFF;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final OpenChat open;
    private TestSingleplayerContext world;
    private List<ChatTab> tabs = List.of();

    Showcase(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
        this.open = new OpenChat(context);
    }

    void run() {
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(false)
                .adjustSettings(settings -> {
                    settings.setSeed(SEED);
                    settings.setAllowCommands(true);
                })
                .create()) {
            this.world = world;
            buildWorld();
            context.getInput().resizeWindow(WIDTH, HEIGHT);
            context.runOnClient(mc -> {
                mc.options.guiScale().set(GUI_SCALE);
                mc.resizeGui();
                mc.options.gamma().set(1.0);
                mc.options.showAutosaveIndicator().set(false);
                mc.options.tutorialStep = TutorialSteps.NONE;
                mc.options.chunkSectionFadeInTime().set(0.0);
                mc.options.renderDistance().set(VIEW_DISTANCE);
                // The server only learns about it when somebody closes the options
                mc.options.broadcastOptions();
                prepare();
            });
            takeChat();
            takeScreens();
            takeServer();
        }
    }

    private void buildWorld() {
        TestServerContext server = world.getServer();
        for (String rule : List.of("send_command_feedback", "advance_time", "advance_weather", "spawn_mobs")) {
            server.runCommand("gamerule " + rule + " false");
        }
        server.runCommand("gamemode spectator @a");
        server.runOnServer(minecraft -> {
            ServerLevel level = minecraft.overworld();
            eachChunk((x, z) -> level.getChunk(x, z) != null);
            new ShowcaseWorld(level).build();
        });
        ShowcaseWorld.PLAYERS.forEach(server::runCommand);
    }

    /** @param place position around the middle of the square, then the direction */
    private void go(int time, double x, double y, double z, int yaw, int pitch) {
        BlockPos middle = ShowcaseWorld.MIDDLE;
        double targetX = middle.getX() + .5 + x;
        double targetY = middle.getY() + y;
        double targetZ = middle.getZ() + .5 + z;
        world.getServer().runCommand("time set " + time);
        world.getServer().runCommand("tp @a %s %s %s %d %d".formatted(targetX, targetY, targetZ, yaw, pitch));
        context.waitFor(mc -> mc.player.position().distanceTo(new Vec3(targetX, targetY, targetZ)) < .1
                              && mc.level.getOverworldClockTime() % 24000 == time
                              && eachChunk((chunkX, chunkZ) ->
                                      mc.level.getChunkSource().hasChunk(chunkX, chunkZ)), 1200);
        // The game notices new chunks in the next tick
        context.waitTick();
        context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 400);
    }

    private static boolean eachChunk(BiPredicate<Integer, Integer> check) {
        BlockPos middle = ShowcaseWorld.MIDDLE;
        for (int x = -VIEW_RADIUS; x <= VIEW_RADIUS; x++) {
            for (int z = -VIEW_RADIUS; z <= VIEW_RADIUS; z++) {
                // The corners of the square are never sent
                if (Math.hypot(x, z) > VIEW_RADIUS) continue;
                if (!check.test((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z)) return false;
            }
        }
        return true;
    }

    private void prepare() {
        chat.settings().set(Layer.USER, ChatSettings.TIME_ENABLED, "true");
        chat.layout().setStyle(ChatStyle.of(chat.settings()));
        ChatFilter trade = filter("Trade", "selling", Replacement.KEEP, GOLD, null, Notice.NONE);
        ChatFilter restart = filter("Restart", "restarts in", Replacement.KEEP, RED, null, Notice.TOAST);
        ChatFilter ads = filter("Advertising", "join my server", Replacement.HIDE, null, null, Notice.NONE);
        ChatFilter name = filter("My name", "Alex", Replacement.KEEP, BLUE, 0x224466, Notice.TOAST);
        chat.filters().set(List.of(trade, restart, ads, name));

        ChatTab all = ChatTab.create("All");
        ChatTab friends = ChatTab.create("Friends").withMatch(TabMatch.CONTAINS).withText("[Friends]");
        ChatTab server = ChatTab.create("Server").withMatch(TabMatch.SERVER);
        ChatTab market = ChatTab.create("Trade").withMatch(TabMatch.FILTER).withFilters(List.of(trade.id()));
        tabs = List.of(all, friends, server, market);
    }

    /** The other tabs are in the big window. */
    private void openWindows(WindowState... windows) {
        List<String> own = Stream.of(windows).flatMap(window -> window.tabs().stream()).toList();
        List<String> rest = tabs.stream().map(ChatTab::id).filter(id -> !own.contains(id)).toList();
        WindowState big = new WindowState(rest, rest.getFirst(), new Placement(0, 1, 330, 170), 100, false);
        context.runOnClient(mc -> chat.layout().setLayout(
                new Layout(tabs, Stream.concat(Stream.of(big), Stream.of(windows)).toList())
        ));
    }

    private WindowState window(int tab, double x, double y, int width, int height) {
        String id = tabs.get(tab).id();
        return new WindowState(List.of(id), id, new Placement(x, y, width, height), 100, false);
    }

    private void takeChat() {
        openWindows(window(MARKET, 1, 1, 270, 72), window(FRIENDS, 0, 0, 230, 80));
        go(1000, 2, 15, -34, -24, 23);
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.toastManager().clear();
            say(1, "Mia", "", "Good morning everyone!");
            say(2, "Ben", "", "selling 64 oak logs for 2 diamonds");
            say(3, "Lena", "[Friends] ", "Who wants to go to the End later?");
            server("Welcome! 24 players are online.", GREEN);
            say(4, "Tom", "[Friends] ", "Me, I still need an elytra");
            say(5, "Finn", "", "Is the market open today?");
            say(6, "Sara", "", "selling enchanted books, /warp sara");
            server("The server restarts in 30 minutes", RED);
            say(1, "Mia", "[Friends] ", "Count me in ❤");
            say(2, "Ben", "", "Still selling oak logs, now 1 diamond");
            say(3, "Lena", "", "Nice house, Alex!");
            mc.gui.toastManager().clear();
        });
        open.open();
        picture("windows");
        open.close();

        openWindows();
        go(12500, -11, 3.6, -13, 38, 6);
        open.open();
        int height = context.computeOnClient(mc -> mc.getWindow().getGuiScaledHeight());
        open.clickAt(311, height - 194);
        picture("window-menu");
        open.close();

        openWindows();
        go(1500, -12, 4.5, 6, 14, 5);
        open.open();
        open.rightClickAt(150, height - 57);
        picture("message-menu");
        open.close();

        openWindows(window(FRIENDS, 0, 0, 230, 80));
        go(13600, 0, 3.2, 10, -22, -4);
        open.open();
        context.getInput().typeChars("See you at the portal in five minutes, do not be late :");
        context.getInput().pressKey(InputConstants.KEY_TAB);
        picture("typing");
        open.close();
    }

    private void takeScreens() {
        go(1000, 8, 3.4, -10, -58, 4);
        context.runOnClient(mc -> chat.openFilters());
        pointer.waitFor("new");
        picture("filters");
        pointer.click("edit:" + context.computeOnClient(mc -> chat.filters().list().getLast().id()));
        pointer.waitFor("replacement");
        picture("filter-editor");
        context.setScreen(() -> null);

        go(12600, -8, 3.4, -10, 58, 4);
        context.runOnClient(mc -> TabEditor.open(
                chat.screens(), chat.layout(), chat.history(), chat.filters(), chat::openFilters, I18n::get,
                chat.measurer(), chat.layout().layout().tabs().getLast().id()
        ));
        pointer.waitFor("manage_filters");
        picture("tab-editor");
        context.setScreen(() -> null);

        go(13600, 0, 13, -36, 0, 16);
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:time");
        picture("settings");
        context.setScreen(() -> null);
    }

    private void takeServer() {
        openWindows(window(MARKET, 1, 1, 270, 72), window(FRIENDS, 0, 0, 230, 80));
        go(1500, 0, 3, -27, 0, -3);
        ServerCheck server = new ServerCheck(context, chat);
        server.offer();
        pointer.waitFor("accept");
        pointer.click("logo");
        picture("server-setup");
        pointer.click("accept");
        context.waitFor(mc -> mc.gui.screen() == null);
        context.runOnClient(mc -> {
            say(4, "Tom", "[Team] ", "Can somebody look at the market?");
            server("[Report] Ben: Somebody is spamming", GRAY);
        });
        go(13000, 24, 16, -30, 14, 22);
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        open.open();
        picture("server-look");
        open.close();
    }

    private void picture(String name) {
        context.waitTicks(2);
        context.takeScreenshot("showcase-" + name);
    }

    private void say(int id, String name, String tag, String text) {
        ChatText line = ChatText.of(tag, TextStyle.EMPTY.withColor(GREEN))
                .append(ChatText.of(name, TextStyle.EMPTY.withColor(BLUE)))
                .append(ChatText.of(": " + text));
        ChatMessage message = ChatMessage.received(
                line, MessageSource.SERVER, Instant.now(), new Sender(new UUID(0, id), name), null, null
        );
        ChatMessage filtered = chat.filters().process(message);
        if (filtered != null) chat.history().add(filtered);
    }

    private void server(String text, int color) {
        Minecraft.getInstance().gui.hud.getChat().addServerSystemMessage(
                Component.literal(text).withColor(color)
        );
    }

    private ChatFilter filter(
            String name,
            String text,
            Replacement replacement,
            Integer color,
            Integer background,
            Notice notice
    ) {
        return new ChatFilter(
                UUID.randomUUID().toString(), name, true,
                new FilterCondition(FilterMatch.CONTAINS, text, false, FilterSource.ANYONE, "", ""),
                new FilterAction(replacement, "", color, false, background, notice, "", false), List.of()
        );
    }

}
