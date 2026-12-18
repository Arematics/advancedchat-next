package com.arematics.advancedchat.core;

import java.time.Instant;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;

final class Messages {

    private Messages() {
    }

    static ChatMessage server(String text) {
        return server(ChatText.of(text), null);
    }

    static ChatMessage server(ChatText text, NativeHandle signature) {
        return ChatMessage.received(text, MessageSource.SERVER, Instant.EPOCH, null, signature, new Handle("indicator"));
    }

    record Handle(String value) implements NativeHandle {

    }

}
