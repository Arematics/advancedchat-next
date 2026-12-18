package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import com.arematics.advancedchat.api.extension.MessageProcessor;
import com.arematics.advancedchat.api.message.ChatMessage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Runs all processors in a fixed order. Not thread-safe: use it from one thread only. */
public class MessagePipeline {

    private static final int MAX_FAILURES = 5;

    private final List<Step> steps = new ArrayList<>();
    private final BiConsumer<String, RuntimeException> failureListener;

    /** @param failureListener receives the processor id and the error */
    public MessagePipeline(@NotNull BiConsumer<String, RuntimeException> failureListener) {
        this.failureListener = failureListener;
    }

    /** Lower orders run first; equal orders keep their registration order. */
    public void register(@NotNull String id, int order, @NotNull MessageProcessor processor) {
        if (steps.stream().anyMatch(step -> step.id.equals(id))) {
            throw new IllegalArgumentException("Processor already registered: " + id);
        }
        steps.add(new Step(id, order, processor));
        steps.sort(Comparator.comparingInt(step -> step.order));
    }

    /** @return the processed message, or null if a processor hides it */
    public @Nullable ChatMessage process(@NotNull ChatMessage received) {
        ChatMessage message = received;
        for (Step step : steps) {
            if (step.isDisabled()) continue;

            try {
                message = step.processor.process(message);
                step.failures = 0;
            } catch (RuntimeException exception) {
                // One broken extension must not swallow chat messages or disconnect the player
                step.failures++;
                failureListener.accept(step.id, exception);
            }
            if (message == null) return null;
        }
        return message;
    }

    public boolean isDisabled(@NotNull String id) {
        return steps.stream().anyMatch(step -> step.id.equals(id) && step.isDisabled());
    }

    private static final class Step {

        private final String id;
        private final int order;
        private final MessageProcessor processor;
        private int failures;

        private Step(String id, int order, MessageProcessor processor) {
            this.id = id;
            this.order = order;
            this.processor = processor;
        }

        private boolean isDisabled() {
            return failures >= MAX_FAILURES;
        }

    }

}
