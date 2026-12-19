package com.arematics.advancedchat.gametest;

import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.filter.Replacement;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/** Uses the menu of a message in the open chat. Expects the default layout and no filters. */
class MenuCheck {

    private static final int BOTTOM_MARGIN = 40;
    private static final int LINE_HEIGHT = 9;
    private static final int ENTRY_HEIGHT = 14;
    private static final int MARGIN = 3;
    private static final int INPUT_HEIGHT = 28;
    private static final int LATER_MESSAGES = 8;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final OpenChat open;

    MenuCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
        this.open = new OpenChat(context);
    }

    void run() {
        context.runOnClient(mc -> {
            vanilla(mc).clearMessages(false);
            chat.actions().sendChat("hello there");
        });
        context.waitFor(mc -> !messages().isEmpty());
        context.runOnClient(mc -> {
            for (int index = 1; index <= LATER_MESSAGES; index++) {
                vanilla(mc).addServerSystemMessage(Component.literal("Later message " + index));
            }
        });
        open.open();
        context.getInput().typeChars("hi");

        String name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
        choose(LATER_MESSAGES, "reply");
        Checks.equal("reply keeps the typed text", "/msg " + name + " hi", open.input());
        choose(LATER_MESSAGES, "copy");
        Checks.equal("message is copied", "<" + name + "> hello there",
                     context.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));

        choose(LATER_MESSAGES, "remove");
        Checks.equal("message is removed", LATER_MESSAGES, context.computeOnClient(mc -> messages().size()));
        checkFilter(name);
        checkScaled();
        checkRecognizedPlayer(name);
        open.close();
    }

    private void checkFilter(String name) {
        choose(LATER_MESSAGES - 1, "filter");
        pointer.waitFor("replacement");
        context.takeScreenshot("menu-filter");
        pointer.scrollTo("replacement");
        pointer.choose("replacement", Replacement.HIDE.ordinal());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(ChatScreen.class);
        Checks.equal("input survives the filter editor", "/msg " + name + " hi", open.input());

        context.runOnClient(mc -> vanilla(mc).addServerSystemMessage(Component.literal("Later message 1")));
        Checks.equal("new filter works", LATER_MESSAGES, context.computeOnClient(mc -> messages().size()));
        context.runOnClient(mc -> chat.filters().set(List.of()));
    }

    /** Looks like the chat of a server with an own format. */
    private void checkRecognizedPlayer(String name) {
        sendSystem(Component.literal("[VIP] " + name + " [Team] » hello"));
        Checks.equal("player in a server message", name, sender());
        sendSystem(Component.literal(name + " joined the game"));
        Checks.equal("joining is no message", null, sender());

        Component nickname = Component.literal("Nicky").withStyle(style -> style
                .withClickEvent(new ClickEvent.SuggestCommand("/msg Remote_1 ")));
        sendSystem(Component.literal("[Lobby] ").append(nickname).append(": hello from afar"));
        Checks.equal("nickname with a link", "Remote_1", sender());
        Component shownName = context.computeOnClient(mc -> mc.player.getDisplayName());
        sendSystem(Component.literal("").append(shownName).append(": hi"));
        Checks.equal("name with the hover text of the game", name, sender());

        sendSystem(Component.literal(name + ": newest"));
        int y = screenHeight() - BOTTOM_MARGIN - LINE_HEIGHT / 2;
        open.rightClickAt(20, y);
        context.takeScreenshot("menu-recognized");
        // Opens upwards: copy, reply, filter, remove
        open.clickAt(28, y - MARGIN - 2 * ENTRY_HEIGHT - ENTRY_HEIGHT / 2);
        Checks.equal("reply to a recognized player", "/msg " + name + " ", open.input());
    }

    private void sendSystem(Component message) {
        context.runOnClient(mc -> vanilla(mc).addServerSystemMessage(message));
    }

    private String sender() {
        return context.computeOnClient(mc -> {
            Sender sender = messages().getLast().sender();
            return sender == null ? null : sender.name();
        });
    }

    private void checkScaled() {
        context.runOnClient(mc -> mc.options.chatScale().set(0.5));
        context.waitTick();
        int bottom = screenHeight() - BOTTOM_MARGIN;
        // Third newest line, every line is only half as high now
        open.rightClickAt(20, bottom - LINE_HEIGHT * 5 / 4);
        context.takeScreenshot("menu-scaled");
        chooseEntry(20, bottom - LINE_HEIGHT * 5 / 4, "remove");
        Checks.check("menu finds the message with another scale", context.computeOnClient(mc -> messages().stream()
                .noneMatch(message -> message.original().plain().equals("Later message 6"))));
        context.runOnClient(mc -> mc.options.chatScale().set(1.0));
        context.waitTick();
    }

    /** @param line 0 is the newest one */
    private void choose(int line, String entry) {
        int y = screenHeight() - BOTTOM_MARGIN - line * LINE_HEIGHT - LINE_HEIGHT / 2;
        open.rightClickAt(20, y);
        context.takeScreenshot("menu-" + entry);
        chooseEntry(20, y, entry);
    }

    private void chooseEntry(int x, int y, String entry) {
        int[] position = context.computeOnClient(mc -> {
            ChatMessage message = messages().getFirst();
            boolean player = message.sender() != null;
            List<String> keys = player
                    ? List.of("copy", "reply", "filter", "remove")
                    : List.of("copy", "filter", "remove");
            int height = keys.size() * ENTRY_HEIGHT + 2 * MARGIN;
            int top = y + height <= mc.getWindow().getGuiScaledHeight() - INPUT_HEIGHT ? y : y - height;
            return new int[] {x + 8, top + MARGIN + keys.indexOf(entry) * ENTRY_HEIGHT + ENTRY_HEIGHT / 2};
        });
        open.clickAt(position[0], position[1]);
    }

    private int screenHeight() {
        return context.computeOnClient(mc -> mc.getWindow().getGuiScaledHeight());
    }

    private List<ChatMessage> messages() {
        return chat.history().messages();
    }

    private ChatComponent vanilla(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

}
