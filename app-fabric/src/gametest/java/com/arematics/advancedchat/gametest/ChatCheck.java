package com.arematics.advancedchat.gametest;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatDisplay;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import org.slf4j.helpers.NOPLogger;

/** Uses the chat like a player: reading, scrolling, pointing, clicking and typing. */
class ChatCheck {

    private static final int MANY = 5000;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;

    ChatCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
    }

    void run() {
        checkClick(1, 0);
        checkClick(0.5, 0);
        checkClick(1, 1);
        checkInsertion();
        checkLook();
        checkServerSwitch();
        checkVisibility();
        checkInput();
        checkFallback();
        checkManyMessages();
    }

    private void checkClick(double scale, double spacing) {
        clear();
        context.runOnClient(mc -> {
            mc.options.chatScale().set(scale);
            mc.options.chatLineSpacing().set(spacing);
            component(mc).addServerSystemMessage(Component.literal("[Accept]").withStyle(style -> style
                    .withColor(ChatFormatting.GREEN)
                    .withClickEvent(new ClickEvent.RunCommand("/list"))
                    .withHoverEvent(new HoverEvent.ShowText(Component.literal("Runs a command")))));
        });
        openChat();
        pointAtNewestLine(scale);
        context.takeScreenshot("chat-hover-" + scale + "-" + spacing);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitFor(mc -> chat.history().messages().size() == 2);
        Checks.passed("click on [Accept] with scale " + scale + " and spacing " + spacing);

        closeChat();
        context.runOnClient(mc -> {
            mc.options.chatScale().set(1.0);
            mc.options.chatLineSpacing().set(0.0);
        });
    }

    private void checkInsertion() {
        clear();
        context.runOnClient(mc -> component(mc).addServerSystemMessage(
                Component.literal("Player").withStyle(style -> style.withInsertion("inserted"))
        ));
        openChat();
        pointAtNewestLine(1);
        context.getInput().holdShift();
        context.waitTick();
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
        context.getInput().releaseShift();
        Checks.equal("shift click inserts text", "inserted", input());
        closeChat();
    }

    private void checkLook() {
        clear();
        context.runOnClient(mc -> {
            for (int index = 1; index <= 40; index++) {
                component(mc).addServerSystemMessage(Component.literal("Message " + index));
            }
            component(mc).addPlayerMessage(
                    Component.literal("<Player> A long message that has to be wrapped. ".repeat(3)), null,
                    GuiMessageTag.chatNotSecure()
            );
        });
        context.waitTick();
        context.takeScreenshot("chat-closed");
        openChat();
        context.takeScreenshot("chat-open");

        context.getInput().scroll(1);
        context.waitTick();
        context.runOnClient(mc -> component(mc).addServerSystemMessage(Component.literal("New while reading")));
        context.waitTick();
        context.takeScreenshot("chat-scrolled");
        closeChat();
    }

    private void checkServerSwitch() {
        List<ChatMessage> before = chat.history().messages();
        context.runOnClient(mc -> {
            ChatComponent.State state = component(mc).storeState();
            component(mc).clearMessages(true);
            component(mc).restoreState(state);
        });
        Checks.equal("messages survive a server switch behind a proxy", before, chat.history().messages());
    }

    private void checkVisibility() {
        Recorder recorder = new Recorder();
        ChatOverlay overlay = overlay(recorder);
        context.runOnClient(mc -> overlay.showOnly(message -> message.source() != GuiMessageSource.PLAYER));
        Checks.equal("chat visibility", Set.of(MessageSource.SERVER, MessageSource.CLIENT), recorder.sources);
    }

    private void checkInput() {
        openChat();
        context.getInput().typeChars("x".repeat(300));
        context.waitTick();
        Checks.equal("input ends at the limit", 256, input().length());
        context.takeScreenshot("chat-counter");
        closeChat();

        context.getInput().pressKey(options -> options.keyCommand);
        context.waitForScreen(ChatScreen.class);
        context.getInput().typeChars("gamem");
        context.waitTicks(2);
        context.takeScreenshot("chat-suggestions");
        closeChat();
    }

    private void checkFallback() {
        ChatOverlay overlay = overlay(new Recorder());
        List<Boolean> drawn = context.computeOnClient(mc -> {
            GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(mc, new GuiRenderState(), 0, 0);
            var mode = ChatComponent.DisplayMode.FOREGROUND;
            var restricted = ChatComponent.DisplayMode.FOREGROUND_RESTRICTED;
            return List.of(
                    overlay.draw(graphics, mc.font, 0, 0, restricted, false), overlay.scroll(1),
                    overlay.draw(graphics, mc.font, 0, 0, mode, false), overlay.scroll(1)
            );
        });
        Checks.equal("vanilla takes over if needed", List.of(false, false, false, false), drawn);
    }

    private void checkManyMessages() {
        clear();
        Component text = Component.literal("Player").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(": " + "some ordinary words ".repeat(5)).withStyle(ChatFormatting.WHITE));
        double adding = measure(mc -> {
            for (int index = 0; index < MANY; index++) {
                component(mc).addServerSystemMessage(text);
            }
        });
        double resizing = measure(mc -> {
            mc.options.chatWidth().set(0.5);
            draw(mc);
        });
        double drawing = measure(mc -> {
            for (int index = 0; index < 100; index++) {
                draw(mc);
            }
        }) / 100;
        context.runOnClient(mc -> mc.options.chatWidth().set(1.0));
        Checks.equal("history keeps many messages", MANY, chat.history().messages().size());
        Checks.passed(String.format("timing: %.1f ms for %d messages, %.1f ms for a new width, %.3f ms per frame",
                                    adding, MANY, resizing, drawing));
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

    private ChatOverlay overlay(ChatDisplay display) {
        return context.computeOnClient(mc -> new ChatOverlay(mc, display, chat.converter(), chat.heads(), chat.corners(), NOPLogger.NOP_LOGGER));
    }

    private void openChat() {
        context.getInput().pressKey(options -> options.keyChat);
        context.waitForScreen(ChatScreen.class);
        context.waitTick();
    }

    private void closeChat() {
        context.runOnClient(mc -> {
            if (mc.gui.screen() != null) mc.gui.setScreen(null);
            component(mc).discardDraft();
        });
        context.waitTick();
    }

    private void pointAtNewestLine(double scale) {
        double[] position = context.computeOnClient(mc -> {
            double gui = mc.getWindow().getGuiScale();
            double bottom = Math.floor((mc.getWindow().getGuiScaledHeight() - 40) / scale);
            return new double[] {(4 + 10) * scale * gui, (bottom - 4) * scale * gui};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(2);
    }

    private String input() {
        return context.computeOnClient(mc -> mc.gui.screen().children().stream()
                .filter(EditBox.class::isInstance)
                .map(child -> ((EditBox) child).getValue())
                .findFirst().orElseThrow());
    }

    private void clear() {
        context.runOnClient(mc -> component(mc).clearMessages(false));
    }

    private ChatComponent component(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

    /** A display that cannot draw. */
    private static class Recorder implements ChatDisplay {

        private Set<MessageSource> sources = Set.of();

        @Override
        public void draw(Canvas canvas, ChatFrame frame) {
            throw new IllegalStateException("Broken on purpose");
        }

        @Override
        public void scroll(int lines) {
        }

        @Override
        public void scrollToEnd() {
        }

        @Override
        public void showOnly(Set<MessageSource> sources) {
            this.sources = sources;
        }

        @Override
        public boolean press(int x, int y, boolean primary) {
            return false;
        }

        @Override
        public boolean drag(int x, int y) {
            return false;
        }

        @Override
        public boolean release(int x, int y) {
            return false;
        }

        @Override
        public String startInput(String input) {
            return input;
        }

    }

}
