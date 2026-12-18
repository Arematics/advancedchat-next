package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.LayoutFile;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.arematics.advancedchat.core.layout.WindowState;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/** Arranges tabs and windows with the real mouse. Expects the default layout and the default chat options. */
class LayoutCheck {

    private static final int BAR_HEIGHT = 12;
    private static final int TAB_PADDING = 8;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;

    LayoutCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run() {
        Layout initial = layout();
        Checks.equal("first tab", "All", context.computeOnClient(mc -> nameOf(initial.tabs().getFirst())));

        checkCreating();
        checkFiltering();
        checkWindows();
        checkClicks();
        checkStartInput();
        checkDeleting();
        checkLoad();
        context.runOnClient(mc -> chat.layout().setLayout(initial));
    }

    private void checkCreating() {
        openChat();
        clickAt(tabX(1) + 5, vanillaBar());
        pointer.waitFor("name");
        pointer.click("name");
        context.getInput().pressKey(InputConstants.KEY_END);
        for (int index = 0; index < "New tab".length(); index++) {
            context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        }
        context.getInput().typeChars("Trade");
        pointer.chooseLastOption("match");
        pointer.waitFor("text");
        pointer.click("text");
        context.getInput().typeChars("([");
        context.waitTicks(2);
        context.takeScreenshot("tabs-editor-mistake");
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        context.getInput().typeChars("^Trade:");
        pointer.click("start_input");
        context.getInput().typeChars("/me trades ");
        context.waitTicks(2);
        context.takeScreenshot("tabs-editor");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(ChatScreen.class);

        ChatTab tab = layout().tabs().getLast();
        Checks.equal("tab is created in the editor", new ChatTab(
                tab.id(), "Trade", TabMatch.REGEX, "^Trade:", "/me trades ", false
        ), tab);
        Checks.equal("layout is stored", layout(), stored());
    }

    private void checkFiltering() {
        clickAt(tabX(0) + 3, vanillaBar());
        context.runOnClient(mc -> {
            component(mc).clearMessages(false);
            for (int index = 1; index <= 12; index++) {
                component(mc).addServerSystemMessage(Component.literal("Trade: offer " + index));
                component(mc).addServerSystemMessage(Component.literal("Small talk " + index));
            }
        });
        context.waitTick();
        context.takeScreenshot("tabs-unread");
        clickAt(tabX(1) + 3, vanillaBar());
        context.takeScreenshot("tabs-trade");
        Checks.equal("click shows the tab", trade(), layout().windows().getFirst().active());
    }

    private void checkWindows() {
        drag(tabX(1) + 3, vanillaBar(), 200, 40);
        Checks.equal("tab is pulled out of the window", 2, layout().windows().size());
        Placement detached = window().placement();

        // The empty part of the bar is just right of the plus
        int[] bar = detachedBar();
        drag(bar[0] + 80, bar[1], bar[0] + 80 + 30, bar[1] + 20);
        Checks.check("window is moved", window().placement().y() > detached.y());

        bar = detachedBar();
        int right = bar[0] + window().placement().width() - 3;
        drag(right, bar[1], right - 150, bar[1] + 60);
        Checks.check("window is resized", window().placement().width() < detached.width()
                                          && window().placement().height() < detached.height());
        context.takeScreenshot("windows-open");
        Checks.equal("windows are stored", layout(), stored());

        closeChat();
        context.takeScreenshot("windows-closed");
        context.getInput().resizeWindow(1600, 900);
        context.waitTick();
        context.takeScreenshot("windows-large");
        context.getInput().resizeWindow(854, 480);
        context.waitTick();
    }

    private void checkClicks() {
        openChat();
        context.runOnClient(mc -> component(mc).addServerSystemMessage(Component.literal("Trade: [Accept]")
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/list")))));
        int before = chat.history().messages().size();
        int[] bar = detachedBar();
        clickAt(bar[0] + 10, bar[1] - BAR_HEIGHT / 2 + BAR_HEIGHT + window().placement().height() - 4);
        context.waitFor(mc -> chat.history().messages().size() > before);
        Checks.passed("click on text in an own window");

        bar = detachedBar();
        moveTo(bar[0] + 10, bar[1] + 20);
        context.getInput().scroll(1);
        context.waitTick();
        context.takeScreenshot("windows-scrolled");
        closeChat();
    }

    private void checkStartInput() {
        openChat();
        Checks.equal("start text of the current tab", "/me trades ", input());
        clickAt(tabX(0) + 3, vanillaBar());
        Checks.equal("start text leaves with its tab", "", input());
        context.getInput().typeChars("typed");
        int[] bar = detachedBar();
        clickAt(bar[0] + 5, bar[1]);
        context.takeScreenshot("windows-current");
        Checks.equal("typed text stays", "typed", input());
        closeChat();
        openChat();
        Checks.equal("small window in front of the big one gets the click", "/me trades ", input());
        closeChat();
    }

    private void checkDeleting() {
        openChat();
        int[] bar = detachedBar();
        moveTo(bar[0] + 5, bar[1]);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        pointer.waitFor("delete");
        context.getInput().resizeWindow(1600, 900);
        context.waitTick();
        context.takeScreenshot("tabs-editor-large");
        pointer.click("delete");
        context.waitForScreen(ChatScreen.class);
        context.getInput().resizeWindow(854, 480);
        Checks.equal("tab and its window are deleted", 1, layout().windows().size());
        closeChat();
    }

    private void checkLoad() {
        List<ChatTab> tabs = IntStream.range(0, 8).mapToObj(index -> new ChatTab(
                "load-" + index, "Load " + index, TabMatch.REGEX, "message .*" + index, "", false
        )).toList();
        List<WindowState> windows = new ArrayList<>();
        tabs.forEach(tab -> windows.add(new WindowState(
                List.of(tab.id()), tab.id(), new Placement(windows.size() / 7.0, 0.5, 120, 90), 100, false
        )));
        context.runOnClient(mc -> {
            chat.layout().setLayout(new Layout(tabs, windows));
            chat.history().configure(10000, 0);
            component(mc).clearMessages(false);
            draw(mc);
        });
        double adding = measure(mc -> {
            for (int index = 0; index < 10000; index++) {
                component(mc).addServerSystemMessage(Component.literal("Some ordinary message number " + index));
            }
        });
        double drawing = measure(mc -> {
            for (int index = 0; index < 100; index++) {
                draw(mc);
            }
        }) / 100;
        Checks.equal("long history", 10000, chat.history().messages().size());
        Checks.check(String.format("8 windows: %.3f ms per message, %.3f ms per frame", adding / 10000, drawing),
                     adding / 10000 < 1 && drawing < 2);
        openChat();
        context.takeScreenshot("windows-many");
        closeChat();
        context.runOnClient(mc -> {
            chat.history().configure(5000, 0);
            component(mc).clearMessages(false);
        });
    }

    private void draw(Minecraft minecraft) {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, new GuiRenderState(), 0, 0);
        component(minecraft).extractRenderState(
                graphics, minecraft.font, 0, 0, 0, ChatComponent.DisplayMode.FOREGROUND, false
        );
    }

    private double measure(Consumer<Minecraft> task) {
        return context.computeOnClient(mc -> {
            long start = System.nanoTime();
            task.accept(mc);
            return (System.nanoTime() - start) / 1e6;
        });
    }

    private Layout layout() {
        return context.computeOnClient(mc -> chat.layout().layout());
    }

    private Layout stored() {
        try {
            return new LayoutFile(
                    FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next/layout.json")
            ).read();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private String trade() {
        return layout().tabs().getLast().id();
    }

    private WindowState window() {
        return layout().windows().stream()
                .filter(window -> window.tabs().contains(trade()))
                .findFirst().orElseThrow();
    }

    /** @return left edge and middle of the tab bar of the pulled out window */
    private int[] detachedBar() {
        Placement place = window().placement();
        return context.computeOnClient(mc -> {
            int room = mc.getWindow().getGuiScaledHeight() - 16 - place.height() - BAR_HEIGHT;
            return new int[] {
                    (int) Math.round(place.x() * (mc.getWindow().getGuiScaledWidth() - place.width())),
                    (int) Math.round(place.y() * room) + BAR_HEIGHT / 2
            };
        });
    }

    /** @return middle of the tab bar above the place of the vanilla chat */
    private int vanillaBar() {
        return context.computeOnClient(mc -> {
            int lines = component(mc).getLinesPerPage();
            return mc.getWindow().getGuiScaledHeight() - 40 - lines * 9 - BAR_HEIGHT / 2;
        });
    }

    /** @return left edge of a tab in the first window, or of the plus after the last one */
    private int tabX(int position) {
        return context.computeOnClient(mc -> chat.layout().layout().tabs().stream()
                .limit(position)
                .mapToInt(tab -> mc.font.width(nameOf(tab)) + TAB_PADDING + 1)
                .sum());
    }

    private String nameOf(ChatTab tab) {
        return TabEditor.nameOf(tab, I18n::get);
    }

    private void drag(int fromX, int fromY, int toX, int toY) {
        moveTo(fromX, fromY);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        moveTo((fromX + toX) / 2, (fromY + toY) / 2);
        context.takeScreenshot("dragging");
        moveTo(toX, toY);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void clickAt(int x, int y) {
        moveTo(x, y);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void moveTo(int x, int y) {
        double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        context.getInput().setCursorPos(x * scale, y * scale);
        context.waitTick();
    }

    private String input() {
        return context.computeOnClient(mc -> mc.gui.screen().children().stream()
                .filter(EditBox.class::isInstance)
                .map(child -> ((EditBox) child).getValue())
                .findFirst().orElseThrow());
    }

    private void openChat() {
        context.getInput().pressKey(options -> options.keyChat);
        context.waitForScreen(ChatScreen.class);
        context.waitTick();
    }

    private void closeChat() {
        context.runOnClient(mc -> {
            mc.gui.setScreen(null);
            component(mc).discardDraft();
        });
        context.waitTick();
    }

    private ChatComponent component(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

}
