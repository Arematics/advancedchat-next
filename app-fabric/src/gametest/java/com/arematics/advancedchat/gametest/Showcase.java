package com.arematics.advancedchat.gametest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.chat.Component;

/** Takes the pictures of the README. They show the real mod, see scripts/pictures.sh. */
class Showcase {

    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final int GUI_SCALE = 3;
    private static final String SEED = "advancedchat";

    private static final int GRAY = 0xAAAAAA;
    private static final int GOLD = 0xFFAA00;
    private static final int GREEN = 0x55FF55;
    private static final int RED = 0xFF5555;
    private static final int BLUE = 0x55FFFF;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final OpenChat open;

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
            context.getInput().resizeWindow(WIDTH, HEIGHT);
            context.runOnClient(mc -> {
                mc.options.guiScale().set(GUI_SCALE);
                mc.resizeGui();
                mc.options.tutorialStep = TutorialSteps.NONE;
                mc.player.connection.sendCommand("time set 2000");
                mc.player.connection.sendCommand("gamemode spectator");
            });
            world.getConnection().waitForChunksRender();
            context.waitFor(mc -> mc.player.isSpectator());
            context.runOnClient(mc -> mc.player.connection.sendCommand("tp @s ~ ~12 ~ 30 15"));
            context.waitTicks(40);
            world.getConnection().waitForChunksRender();

            context.runOnClient(mc -> prepare());
            takeChat();
            takeScreens();
            takeServer();
        }
    }

    private void prepare() {
        chat.settings().set(Layer.USER, ChatSettings.TIME_ENABLED, "true");
        chat.layout().setStyle(ChatStyle.of(chat.settings()));
        ChatFilter trade = filter("Trade", "selling", GOLD, null, Notice.NONE);
        ChatFilter name = filter("My name", "Alex", BLUE, 0x224466, Notice.TOAST);
        chat.filters().set(List.of(trade, name));

        ChatTab all = ChatTab.create("All");
        ChatTab friends = ChatTab.create("Friends").withMatch(TabMatch.CONTAINS).withText("[Friends]");
        ChatTab server = ChatTab.create("Server").withMatch(TabMatch.SERVER);
        ChatTab market = ChatTab.create("Trade").withMatch(TabMatch.FILTER).withFilters(List.of(trade.id()));
        chat.layout().setLayout(new Layout(List.of(all, friends, server, market), List.of(
                new WindowState(List.of(all.id(), server.id()), all.id(), new Placement(0, 1, 330, 170), 100, false),
                new WindowState(List.of(market.id()), market.id(), new Placement(1, 0.52, 270, 72), 100, false),
                new WindowState(List.of(friends.id()), friends.id(), new Placement(1, 0, 230, 80), 100, false)
        )));
    }

    private void takeChat() {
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
        context.waitTicks(2);
        picture("windows");
        int[] dots = context.computeOnClient(mc -> new int[] {330 - 24 + 5, mc.getWindow().getGuiScaledHeight() - 16 - 178});
        open.clickAt(dots[0], dots[1]);
        picture("window-menu");
        open.close();
    }

    private void takeScreens() {
        context.runOnClient(mc -> chat.openFilters());
        pointer.waitFor("new");
        picture("filters");
        pointer.click("edit:" + context.computeOnClient(mc -> chat.filters().list().getLast().id()));
        pointer.waitFor("replacement");
        picture("filter-editor");
        context.setScreen(() -> null);

        context.runOnClient(mc -> TabEditor.open(
                chat.screens(), chat.layout(), chat.history(), chat.filters(), chat::openFilters, I18n::get,
                chat.measurer(), chat.layout().layout().tabs().getLast().id()
        ));
        pointer.waitFor("manage_filters");
        picture("tab-editor");
        context.setScreen(() -> null);

        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:time");
        picture("settings");
        context.setScreen(() -> null);
    }

    private void takeServer() {
        ServerCheck server = new ServerCheck(context, chat);
        server.offer();
        pointer.waitFor("accept");
        picture("server-setup");
        pointer.click("accept");
        context.waitFor(mc -> mc.gui.screen() == null);
        context.runOnClient(mc -> {
            say(4, "Tom", "[Team] ", "Can somebody look at the market?");
            server("[Report] Ben: Somebody is spamming", GRAY);
        });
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

    private ChatFilter filter(String name, String text, int color, Integer background, Notice notice) {
        return new ChatFilter(
                UUID.randomUUID().toString(), name, true,
                new FilterCondition(FilterMatch.CONTAINS, text, false, FilterSource.ANYONE, "", ""),
                new FilterAction(Replacement.KEEP, "", color, false, background, notice, "", false), List.of()
        );
    }

}
