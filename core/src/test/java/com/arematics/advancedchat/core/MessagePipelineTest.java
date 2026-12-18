package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import org.junit.jupiter.api.Test;

class MessagePipelineTest {

    private final List<String> failures = new ArrayList<>();
    private final MessagePipeline pipeline = new MessagePipeline((id, exception) -> failures.add(id));

    @Test
    void processingKeepsIdentityOriginalSignatureAndIndicator() {
        pipeline.register("replace", 0, message -> message.withDisplay(ChatText.of("changed")));
        pipeline.register("color", 1, message -> message.withBackground(0x80FF0000));
        ChatMessage received = Messages.server(ChatText.of("hello"), new Messages.Handle("signature"));

        ChatMessage result = pipeline.process(received);

        assertEquals("changed", result.display().plain());
        assertEquals(0x80FF0000, result.background());
        assertEquals(received.id(), result.id());
        assertEquals("hello", result.original().plain());
        assertEquals(new Messages.Handle("signature"), result.signature());
        assertEquals(new Messages.Handle("indicator"), result.indicator());
    }

    @Test
    void runsByOrderNotByRegistration() {
        pipeline.register("second", 10, message -> append(message, "b"));
        pipeline.register("first", -10, message -> append(message, "a"));

        assertEquals("ab", pipeline.process(Messages.server("")).display().plain());
    }

    @Test
    void hiddenMessageStopsProcessing() {
        pipeline.register("hide", 0, message -> null);
        pipeline.register("unreachable", 1, message -> {
            throw new AssertionError("must not run");
        });

        assertNull(pipeline.process(Messages.server("secret")));
    }

    @Test
    void brokenProcessorIsSkippedAndFinallyDisabled() {
        pipeline.register("broken", 0, message -> {
            throw new IllegalStateException("bug");
        });
        pipeline.register("working", 1, message -> append(message, "!"));

        for (int index = 0; index < 4; index++) pipeline.process(Messages.server("hi"));
        assertFalse(pipeline.isDisabled("broken"));

        for (int index = 0; index < 3; index++) {
            assertEquals("hi!", pipeline.process(Messages.server("hi")).display().plain());
        }
        assertTrue(pipeline.isDisabled("broken"));
        assertEquals(5, failures.size());
    }

    private ChatMessage append(ChatMessage message, String suffix) {
        return message.withDisplay(message.display().append(ChatText.of(suffix)));
    }

}
