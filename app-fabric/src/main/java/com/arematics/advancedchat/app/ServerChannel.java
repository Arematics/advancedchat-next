package com.arematics.advancedchat.app;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import com.arematics.advancedchat.core.server.ServerLink;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** Receives plain text, so plugins need nothing but the channel. */
public final class ServerChannel {

    private ServerChannel() {
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().registerLarge(Message.TYPE, Message.CODEC, ServerLink.MAX_LENGTH);
    }

    /** @param receiver called on the main thread */
    static void listen(@NotNull Consumer<String> receiver) {
        ClientPlayNetworking.registerGlobalReceiver(
                Message.TYPE, (message, context) -> receiver.accept(message.json())
        );
    }

    public record Message(@NotNull String json) implements CustomPacketPayload {

        public static final Type<Message> TYPE = new Type<>(Identifier.parse(ServerLink.CHANNEL));

        private static final StreamCodec<RegistryFriendlyByteBuf, Message> CODEC = StreamCodec.of(
                (buffer, message) -> buffer.writeBytes(message.json.getBytes(StandardCharsets.UTF_8)), Message::read
        );

        @Override
        public @NotNull Type<Message> type() {
            return TYPE;
        }

        private static Message read(ByteBuf buffer) {
            int length = buffer.readableBytes();
            if (length > ServerLink.MAX_LENGTH) throw new DecoderException("Message is too long: " + length);

            byte[] bytes = new byte[length];
            buffer.readBytes(bytes);
            return new Message(new String(bytes, StandardCharsets.UTF_8));
        }

    }

}
