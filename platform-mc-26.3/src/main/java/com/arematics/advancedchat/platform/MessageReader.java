package com.arematics.advancedchat.platform;

import java.time.Instant;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.ChatFeed;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Translates vanilla chat events for a feed. Keeps the mixins free of logic. */
public class MessageReader {

    private final ChatFeed feed;
    private final TextConverter converter;

    public MessageReader(@NotNull ChatFeed feed, @NotNull TextConverter converter) {
        this.feed = feed;
        this.converter = converter;
    }

    public void received(@NotNull GuiMessage message, @Nullable Sender sender) {
        MessageSignature signature = message.signature();
        GuiMessageTag tag = message.tag();
        feed.received(ChatMessage.received(
                converter.toChatText(message.content()),
                toSource(message.source()),
                Instant.now(),
                sender,
                signature == null ? null : new NativeSignature(signature),
                tag == null ? null : new NativeIndicator(tag)
        ));
    }

    public void deleted(@NotNull MessageSignature signature) {
        feed.deleted(new NativeSignature(signature));
    }

    public void cleared() {
        feed.cleared();
    }

    private MessageSource toSource(GuiMessageSource source) {
        return switch (source) {
            case PLAYER -> MessageSource.PLAYER;
            case SYSTEM_SERVER -> MessageSource.SERVER;
            case SYSTEM_CLIENT -> MessageSource.CLIENT;
        };
    }

}
