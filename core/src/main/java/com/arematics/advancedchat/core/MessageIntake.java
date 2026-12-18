package com.arematics.advancedchat.core;

import java.util.List;
import java.util.function.BooleanSupplier;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.ChatFeed;
import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;

/** Leads everything the platform reports through the pipeline into the history. */
public class MessageIntake implements ChatFeed {

    private final MessagePipeline pipeline;
    private final MessageHistory history;
    private final BooleanSupplier clearOnLeave;

    public MessageIntake(
            @NotNull MessagePipeline pipeline,
            @NotNull MessageHistory history,
            @NotNull BooleanSupplier clearOnLeave
    ) {
        this.clearOnLeave = clearOnLeave;
        this.pipeline = pipeline;
        this.history = history;
    }

    @Override
    public void received(@NotNull ChatMessage message) {
        ChatMessage processed = pipeline.process(message);
        if (processed == null) return;

        history.add(processed);
    }

    @Override
    public void deleted(@NotNull NativeHandle signature) {
        history.removeBySignature(signature);
    }

    @Override
    public void cleared(boolean leaving) {
        if (leaving && !clearOnLeave.getAsBoolean()) return;

        history.clear();
    }

    @Override
    public @NotNull Runnable preserve() {
        List<ChatMessage> messages = history.messages();
        return () -> history.restore(messages);
    }

}
