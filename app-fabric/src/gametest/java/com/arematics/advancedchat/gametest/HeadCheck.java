package com.arematics.advancedchat.gametest;

import java.time.Instant;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.config.Layer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;

/** Draws real heads and checks that texts next to them are still clicked where they are shown. */
class HeadCheck {

    private static final int BOTTOM_MARGIN = 40;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OpenChat open;

    HeadCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.open = new OpenChat(context);
    }

    void run() {
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.hud.getChat().addServerSystemMessage(Component.literal("A message of the server"));
            for (int index = 1; index <= 3; index++) {
                chat.history().add(from(new Sender(new UUID(0, index), "Gone" + index), "I have left already"));
            }
            chat.history().add(from(new Sender(null, "Remote"), "Only my name is known"));
            chat.history().add(from(new Sender(new UUID(0, 4), "Long"), "many words ".repeat(12)));
            chat.actions().sendChat("hello");
        });
        context.waitFor(mc -> chat.history().messages().size() == 7);
        context.takeScreenshot("heads-closed");

        String name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
        int y = context.computeOnClient(mc -> mc.getWindow().getGuiScaledHeight()) - BOTTOM_MARGIN - 4;
        open.open();
        context.takeScreenshot("heads");
        open.clickAt(8, y);
        Checks.equal("click on a head does nothing", "", open.input());
        open.clickAt(4 + 10 + 10, y);
        Checks.check("name next to a head can be clicked", open.input().contains(name));
        open.close();

        show(false);
        open.open();
        open.clickAt(4 + 8, y);
        Checks.check("name without a head can be clicked", open.input().contains(name));
        context.takeScreenshot("heads-off");
        open.close();
        show(true);
    }

    private void show(boolean heads) {
        context.runOnClient(mc -> {
            chat.settings().set(Layer.USER, ChatSettings.HEADS, Boolean.toString(heads));
            chat.layout().setStyle(ChatStyle.of(chat.settings()));
        });
        context.waitTick();
    }

    private ChatMessage from(Sender sender, String text) {
        ChatText shown = ChatText.of(sender.name() + ": " + text);
        return ChatMessage.received(shown, MessageSource.SERVER, Instant.now(), sender, null, null);
    }

}
