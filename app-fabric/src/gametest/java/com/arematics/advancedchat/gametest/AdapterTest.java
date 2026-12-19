package com.arematics.advancedchat.gametest;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.app.AdvancedChatClient;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.Textures;
import com.arematics.advancedchat.platform.TextConverter;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.resources.Identifier;

/** What every platform adapter has to do, checked in the real client. */
public class AdapterTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        String backend = context.computeOnClient(mc -> RenderSystem.getDevice().getDeviceInfo().backendName());
        Checks.check("backend " + backend, backend.equalsIgnoreCase(System.getProperty("advancedchat.test.backend")));

        if (FabricLoader.getInstance().isModLoaded("advancedchatcore")) {
            checkOldVersion(context);
            Checks.finished();
            return;
        }

        AdvancedChat chat = FabricLoader.getInstance()
                .getEntrypoints("client", ClientModInitializer.class).stream()
                .filter(AdvancedChatClient.class::isInstance)
                .map(entrypoint -> Objects.requireNonNull(((AdvancedChatClient) entrypoint).chat()))
                .findFirst().orElseThrow();

        String server = System.getProperty("advancedchat.test.server", "");
        if (!server.isEmpty()) {
            new PaperCheck(context, chat, server).run();
            Checks.finished();
            return;
        }

        if (System.getProperty("advancedchat.test.only", "").equals("showcase")) {
            new Showcase(context, chat).run();
            Checks.finished();
            return;
        }

        checkText(context, chat);
        new UiCheck(context, chat).run("title");
        registerCanvasCheck(chat.converter(), chat.textures());

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            run("messages", () -> checkMessages(context, chat));
            run("actions", () -> checkActions(context, chat));
            context.takeScreenshot("canvas");
            run("ui", () -> new UiCheck(context, chat).run("world"));
            run("chat", () -> new ChatCheck(context, chat).run());
            run("heads", () -> new HeadCheck(context, chat).run());
            run("layout", () -> new LayoutCheck(context, chat).run());
            run("filters", () -> new FilterCheck(context, chat).run());
            run("menu", () -> new MenuCheck(context, chat).run());
            run("input", () -> new InputCheck(context, chat).run());
            run("server", () -> new ServerCheck(context, chat).run());
            run("settings", () -> new SettingsCheck(context, chat).run());
        }
        Checks.check("leaving the world clears the history", chat.history().messages().isEmpty());
        Checks.finished();
    }

    private void checkOldVersion(ClientGameTestContext context) {
        OwoPointer pointer = new OwoPointer(context);
        pointer.waitFor("continue");
        Checks.passed("asks to remove the old AdvancedChat");
        context.takeScreenshot("old-version");
        pointer.click("continue");
        context.waitForScreen(TitleScreen.class);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> vanilla(mc).addServerSystemMessage(Component.literal("chat of the game")));
            context.waitTick();
            context.takeScreenshot("old-version-chat");
        }
        Checks.passed("the chat of the game still works");
    }

    /** Everything runs unless some parts were chosen. */
    private void run(String name, Runnable check) {
        String only = System.getProperty("advancedchat.test.only", "");
        if (only.isEmpty() || List.of(only.split(",")).contains(name)) check.run();
    }

    private void checkText(ClientGameTestContext context, AdvancedChat chat) {
        TextConverter converter = chat.converter();
        Component original = Component.literal("red ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("link").withStyle(style -> style
                        .withBold(false)
                        .withClickEvent(new ClickEvent.RunCommand("/help"))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("tip")))
                        .withInsertion("inserted")))
                .append(Component.translatable("gui.done"));

        ChatText text = context.computeOnClient(mc -> converter.toChatText(original));
        Checks.equal("plain text", original.getString(), text.plain());
        TextStyle red = text.spans().getFirst().style();
        Checks.check("color and bold", Objects.equals(red.color(), 0xFF5555) && red.bold() && red.handle() == null);

        ChatText again = context.computeOnClient(mc -> converter.toChatText(converter.toComponent(text)));
        Checks.equal("round trip keeps everything", text, again);
        var link = converter.toStyle(text.spans().get(1).style());
        Checks.check("click, hover and insertion survive", new ClickEvent.RunCommand("/help").equals(link.getClickEvent())
                                                           && link.getHoverEvent() != null
                                                           && "inserted".equals(link.getInsertion())
                                                           && !link.isBold());

        Component legacy = Component.literal("\u00a7cred \u00a7lbold");
        ChatText codes = context.computeOnClient(mc -> converter.toChatText(legacy));
        Checks.equal("legacy color codes disappear from the text", "red bold", codes.plain());
        Checks.check("legacy color codes become styles", Objects.equals(codes.spans().getFirst().style().color(), 0xFF5555)
                                                         && codes.spans().getLast().style().bold());
        Checks.equal("switched off legacy colors", List.of(TextStyle.EMPTY), context.computeOnClient(mc ->
                converter.toChatText(legacy, false).spans().stream().map(TextSpan::style).toList()));

        int width = chat.measurer().width("red ", red);
        int expected = context.computeOnClient(mc -> mc.font.width(
                Component.literal("red ").withStyle(ChatFormatting.BOLD)
        ));
        Checks.equal("bold text width", expected, width);
    }

    private void checkMessages(ClientGameTestContext context, AdvancedChat chat) {
        context.runOnClient(mc -> vanilla(mc).clearMessages(true));
        Checks.check("clearing empties the history", chat.history().messages().isEmpty());

        context.runOnClient(mc -> {
            vanilla(mc).addServerSystemMessage(Component.literal("from server"));
            vanilla(mc).addClientSystemMessage(Component.literal("from client"));
        });
        List<ChatMessage> messages = chat.history().messages();
        Checks.equal("server and client message", List.of(MessageSource.SERVER, MessageSource.CLIENT),
                     messages.stream().map(ChatMessage::source).toList());
        Checks.check("indicator is kept", messages.getFirst().indicator() != null);

        context.runOnClient(mc -> chat.actions().sendChat("hallo äöü"));
        ChatMessage own = waitForMessage(context, chat, "hallo äöü");
        String name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
        Checks.equal("source of a player message", MessageSource.PLAYER, own.source());
        Checks.check("sender is known", own.sender() != null && own.sender().name().equals(name));

        MessageSignature signature = new MessageSignature(new byte[MessageSignature.BYTES]);
        context.runOnClient(mc -> vanilla(mc).addPlayerMessage(Component.literal("signed"), signature, null));
        ChatMessage signed = waitForMessage(context, chat, "signed");
        Checks.check("no sender left over", signed.sender() == null && signed.signature() != null);
        context.runOnClient(mc -> vanilla(mc).deleteMessage(new MessageSignature(new byte[MessageSignature.BYTES])));
        Checks.check("server can delete a message", !chat.history().messages().contains(signed));
    }

    private void checkActions(ClientGameTestContext context, AdvancedChat chat) {
        ClientActions actions = chat.actions();
        String tooLong = "x".repeat(ClientActions.MAX_CHAT_LENGTH + 1);
        Checks.check("too long message is refused", context.computeOnClient(mc -> {
            try {
                actions.sendChat(tooLong);
                return false;
            } catch (IllegalArgumentException expected) {
                return true;
            }
        }));

        context.runOnClient(mc -> actions.sendCommand("me waves"));
        waitForMessage(context, chat, "waves");
        Checks.passed("command");

        context.runOnClient(mc -> actions.performClick(handle(chat, new ClickEvent.CopyToClipboard("copied"))));
        String copied = context.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        Checks.equal("click copies", "copied", copied);

        context.runOnClient(mc -> actions.performClick(handle(chat, new ClickEvent.RunCommand("/list"))));
        waitForMessage(context, chat, "There are 1 of a max");
        Checks.passed("click runs a command");

        // Text in /me is signed, and Minecraft never signs something the player only clicked
        context.runOnClient(mc -> actions.performClick(handle(chat, new ClickEvent.RunCommand("/me clicked"))));
        context.waitForScreen(ConfirmScreen.class);
        context.setScreen(() -> null);
        Checks.passed("click on a signed command asks first");

        URI uri = URI.create("https://example.com");
        context.runOnClient(mc -> actions.performClick(handle(chat, new ClickEvent.OpenUrl(uri))));
        context.waitForScreen(ConfirmLinkScreen.class);
        context.setScreen(() -> null);
        Checks.passed("click on a link asks first");
    }

    private NativeHandle handle(AdvancedChat chat, ClickEvent event) {
        Component component = Component.literal("click").withStyle(style -> style.withClickEvent(event));
        return Objects.requireNonNull(chat.converter().toChatText(component).spans().getFirst().style().handle());
    }

    private ChatMessage waitForMessage(ClientGameTestContext context, AdvancedChat chat, String content) {
        context.waitFor(mc -> find(chat, content) != null);
        return context.computeOnClient(mc -> find(chat, content));
    }

    private ChatMessage find(AdvancedChat chat, String content) {
        return chat.history().messages().stream()
                .filter(message -> message.original().plain().contains(content))
                .findFirst().orElse(null);
    }

    private ChatComponent vanilla(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

    /** Drawing cannot be asserted reliably, so it ends up in the screenshot "canvas". */
    private void registerCanvasCheck(TextConverter converter, Textures textures) {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("advancedchat-gametest", "canvas"), (graphics, delta) -> {
            GuiCanvas canvas = new GuiCanvas(graphics, Minecraft.getInstance().font, converter, textures, GuiCanvas.Pointer.NONE);
            ChatText text = ChatText.of("Canvas ", TextStyle.EMPTY.withColor(0xFFAA00)).append(ChatText.of("clipped text äöü"));
            canvas.fill(10, 10, 80, 14, 0xC0000000);
            canvas.clipped(10, 10, 80, 14, () -> canvas.text(text, 13, 13, 0xFFFFFFFF));
        });
    }

}
