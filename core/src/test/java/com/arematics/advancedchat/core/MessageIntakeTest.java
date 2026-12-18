package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import org.junit.jupiter.api.Test;

class MessageIntakeTest {

    private boolean clearOnLeave = true;
    private final MessagePipeline pipeline = new MessagePipeline((id, exception) -> {
    });
    private final MessageHistory history = new MessageHistory(10, 0);
    private final MessageIntake intake = new MessageIntake(pipeline, history, () -> clearOnLeave);

    @Test
    void storesTheProcessedMessage() {
        pipeline.register("replace", 0, message -> message.withDisplay(ChatText.of("changed")));

        intake.received(Messages.server("hello"));

        assertEquals("changed", history.messages().getFirst().display().plain());
    }

    @Test
    void hiddenMessageIsNotStored() {
        pipeline.register("hide", 0, message -> null);

        intake.received(Messages.server("hello"));

        assertTrue(history.messages().isEmpty());
    }

    @Test
    void deletesAndClears() {
        intake.received(Messages.server(ChatText.of("signed"), new Messages.Handle("signature")));
        intake.received(Messages.server("other"));

        intake.deleted(new Messages.Handle("signature"));
        assertEquals(1, history.messages().size());

        intake.cleared(false);
        assertTrue(history.messages().isEmpty());
    }

    @Test
    void preservedMessagesComeBackUnchanged() {
        intake.received(Messages.server(ChatText.of("signed"), new Messages.Handle("signature")));
        List<ChatMessage> before = history.messages();

        Runnable restore = intake.preserve();
        intake.cleared(false);
        restore.run();

        assertEquals(before, history.messages());
    }

    @Test
    void leavingClearsOnlyIfWanted() {
        clearOnLeave = false;
        intake.received(Messages.server("hello"));

        intake.cleared(true);
        assertEquals(1, history.messages().size());

        intake.cleared(false);
        assertTrue(history.messages().isEmpty());
    }

}
