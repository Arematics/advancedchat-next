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
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/** Arranges tabs and windows with the real mouse. Expects the default layout and the default chat options. */
class LayoutCheck {

    private static final int BAR_HEIGHT = 16;
    private static final int TAB_PADDING = 10;
    private static final int TAB_GAP = 2;
    private static final int BUTTON_WIDTH = 12;
    private static final int ENTRY_HEIGHT = 14;
    private static final int MENU_MARGIN = 3;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final OpenChat open;

    LayoutCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
        this.open = new OpenChat(context);
    }

    void run() {
        Layout initial = layout();
        Checks.equal("first tab", "All", context.computeOnClient(mc -> nameOf(initial.tabs().getFirst())));

        checkCreating();
        checkFiltering();
        checkTextSize();
        checkWindows();
        checkClicks();
        checkStartInput();
        checkDeleting();
        checkLoad();
        context.runOnClient(mc -> chat.layout().setLayout(initial));
    }

    private void checkCreating() {
        open.open();
        open.clickAt(tabX(1) + 5, vanillaBar());
        context.takeScreenshot("tabs-plus");
        choose(tabX(1) + 5, vanillaBar(), 0);
        pointer.waitFor("name");
        pointer.click("name");
        context.getInput().pressKey(InputConstants.KEY_END);
        for (int index = 0; index < "New tab".length(); index++) {
            context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        }
        context.getInput().typeChars("Trade");
        pointer.choose("match", TabMatch.REGEX.ordinal());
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
                tab.id(), "Trade", TabMatch.REGEX, "^Trade:", "/me trades ", false, List.of()
        ), tab);
        Checks.equal("layout is stored", layout(), stored());
    }

    private void checkFiltering() {
        open.clickAt(tabX(0) + 3, vanillaBar());
        context.runOnClient(mc -> {
            component(mc).clearMessages(false);
            for (int index = 1; index <= 12; index++) {
                component(mc).addServerSystemMessage(Component.literal("Trade: offer " + index));
                component(mc).addServerSystemMessage(Component.literal("Small talk " + index));
            }
        });
        context.waitTick();
        context.takeScreenshot("tabs-unread");
        open.clickAt(tabX(1) + 3, vanillaBar());
        context.takeScreenshot("tabs-trade");
        Checks.equal("click shows the tab", trade(), layout().windows().getFirst().active());
    }

    /** Both tabs are in the same window. */
    private void checkTextSize() {
        open.rightClickAt(tabX(1) + 5, vanillaBar());
        choose(tabX(1) + 5, vanillaBar(), 0);
        pointer.waitFor("scale");
        pointer.scrollTo("scale");
        pointer.clickAt("scale", 0.2, 0.75);
        context.takeScreenshot("tabs-editor-size");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(ChatScreen.class);
        Checks.check("text size is changed for this tab", layout().tabs().getLast().scale() < 100);
        Checks.equal("other tabs keep their text size", 100, layout().tabs().getFirst().scale());
        context.takeScreenshot("tabs-size-small");
        open.clickAt(tabX(0) + 3, vanillaBar());
        context.takeScreenshot("tabs-size-normal");

        Layout changed = layout();
        context.runOnClient(mc -> chat.layout().setLayout(changed.update(changed.tabs().getLast().withScale(100))));
        open.clickAt(tabX(1) + 3, vanillaBar());
    }

    private void checkWindows() {
        drag(tabX(1) + 3, vanillaBar(), 200, 40);
        Checks.equal("tab is pulled out of the window", 2, layout().windows().size());
        Placement detached = window().placement();

        checkMenu();

        // The empty part of the bar is just right of the plus
        int[] bar = detachedBar();
        drag(bar[0] + 80, bar[1], bar[0] + 80 + 30, bar[1] + 20);
        Checks.check("window is moved", window().placement().y() > detached.y());

        bar = detachedBar();
        int right = bar[0] + window().placement().width() - 4;
        drag(right, bar[1], right - 150, bar[1] + 60);
        Checks.check("window is resized", window().placement().width() < detached.width()
                                          && window().placement().height() < detached.height());
        context.takeScreenshot("windows-open");
        Checks.equal("windows are stored", layout(), stored());

        open.close();
        context.takeScreenshot("windows-closed");
        context.getInput().resizeWindow(1600, 900);
        context.waitTick();
        context.takeScreenshot("windows-large");
        context.getInput().resizeWindow(854, 480);
        context.waitTick();
    }

    /** Takes the same way back and forth without dragging. */
    private void checkMenu() {
        Layout before = layout();
        int[] bar = detachedBar();
        int dots = bar[0] + window().placement().width() - 2 * BUTTON_WIDTH + 5;
        open.clickAt(dots, bar[1]);
        context.takeScreenshot("windows-menu");
        choose(dots, bar[1], 0);
        pointer.waitFor("name");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(ChatScreen.class);
        open.rightClickAt(bar[0] + 5, bar[1]);
        choose(bar[0] + 5, bar[1], 2);
        Checks.equal("menu brings the tab back", 1, layout().windows().size());
        open.rightClickAt(tabX(1) + 5, vanillaBar());
        context.takeScreenshot("tabs-menu");
        choose(tabX(1) + 5, vanillaBar(), 1);
        Checks.equal("pinned tab stands in front", trade(), layout().windows().getFirst().tabs().getFirst());
        context.takeScreenshot("tabs-pinned");
        drag(tabX(0) + 3, vanillaBar(), 200, 40);
        Checks.equal("pinned tab stays", 1, layout().windows().size());
        open.rightClickAt(tabX(0) + 5, vanillaBar());
        context.takeScreenshot("tabs-pinned-menu");
        choose(tabX(0) + 5, vanillaBar(), 1);
        open.rightClickAt(tabX(0) + 5, vanillaBar());
        choose(tabX(0) + 5, vanillaBar(), 2);
        Checks.equal("menu gives the tab an own window", 2, layout().windows().size());
        context.takeScreenshot("windows-detached");
        context.runOnClient(mc -> chat.layout().setLayout(before));
        context.waitTick();
    }

    /** @param entry of the menu opened by the click at this point */
    private void choose(int x, int y, int entry) {
        open.clickAt(x + MENU_MARGIN + 5, y + MENU_MARGIN + entry * ENTRY_HEIGHT + ENTRY_HEIGHT / 2);
    }

    private void checkClicks() {
        open.open();
        context.runOnClient(mc -> component(mc).addServerSystemMessage(Component.literal("Trade: [Accept]")
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/list")))));
        int before = chat.history().messages().size();
        int[] bar = detachedBar();
        open.clickAt(bar[0] + 10, bar[1] - BAR_HEIGHT / 2 + BAR_HEIGHT + window().placement().height() - 4);
        context.waitFor(mc -> chat.history().messages().size() > before);
        Checks.passed("click on text in an own window");

        bar = detachedBar();
        open.moveTo(bar[0] + 10, bar[1] + 20);
        context.getInput().scroll(1);
        context.waitTick();
        context.takeScreenshot("windows-scrolled");
        open.close();
    }

    private void checkStartInput() {
        open.open();
        Checks.equal("start text of the current tab", "/me trades ", open.input());
        open.clickAt(tabX(0) + 3, vanillaBar());
        Checks.equal("start text leaves with its tab", "", open.input());
        context.getInput().typeChars("typed");
        int[] bar = detachedBar();
        open.clickAt(bar[0] + 5, bar[1]);
        context.takeScreenshot("windows-current");
        Checks.equal("typed text stays", "typed", open.input());
        open.close();
        open.open();
        Checks.equal("small window in front of the big one gets the click", "/me trades ", open.input());
        open.close();
    }

    private void checkDeleting() {
        open.open();
        int[] bar = detachedBar();
        open.rightClickAt(bar[0] + 5, bar[1]);
        choose(bar[0] + 5, bar[1], 0);
        pointer.waitFor("delete");
        context.getInput().resizeWindow(1600, 900);
        context.waitTick();
        context.takeScreenshot("tabs-editor-large");
        pointer.scrollTo("delete");
        context.takeScreenshot("tabs-editor-end");
        pointer.click("delete");
        context.waitForScreen(ChatScreen.class);
        context.getInput().resizeWindow(854, 480);
        Checks.equal("tab and its window are deleted", 1, layout().windows().size());
        open.close();
    }

    private void checkLoad() {
        List<ChatTab> tabs = IntStream.range(0, 8).mapToObj(index -> new ChatTab(
                "load-" + index, "Load " + index, TabMatch.REGEX, "message .*" + index, "", false, List.of()
        )).toList();
        List<WindowState> windows = new ArrayList<>();
        tabs.forEach(tab -> windows.add(new WindowState(
                List.of(tab.id()), tab.id(), new Placement(windows.size() / 7.0, 0.5, 120, 90), false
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
        open.open();
        context.takeScreenshot("windows-many");
        open.close();
        checkManyTabs(tabs);
        context.runOnClient(mc -> {
            chat.history().configure(5000, 0);
            component(mc).clearMessages(false);
        });
    }

    private void checkManyTabs(List<ChatTab> tabs) {
        List<String> ids = tabs.stream().map(ChatTab::id).toList();
        context.runOnClient(mc -> {
            WindowState window = new WindowState(ids, ids.getFirst(), new Placement(0, 1, 260, 120), false);
            chat.layout().setLayout(new Layout(tabs, List.of(window)));
            component(mc).addServerSystemMessage(Component.literal("Unread in all other tabs"));
        });
        open.open();
        context.takeScreenshot("tabs-many");
        context.runOnClient(mc -> chat.layout().add(ChatTab.create("The newest tab")));
        context.waitTick();
        context.takeScreenshot("tabs-many-end");
        open.close();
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
        return TAB_GAP + context.computeOnClient(mc -> chat.layout().layout().tabs().stream()
                .limit(position)
                .mapToInt(tab -> mc.font.width(nameOf(tab)) + TAB_PADDING + TAB_GAP)
                .sum());
    }

    private String nameOf(ChatTab tab) {
        return TabEditor.nameOf(tab, I18n::get);
    }

    private void drag(int fromX, int fromY, int toX, int toY) {
        open.moveTo(fromX, fromY);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        open.moveTo((fromX + toX) / 2, (fromY + toY) / 2);
        context.takeScreenshot("dragging");
        open.moveTo(toX, toY);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private ChatComponent component(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

}
