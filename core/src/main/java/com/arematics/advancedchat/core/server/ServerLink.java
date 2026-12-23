package com.arematics.advancedchat.core.server;

import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.function.Consumer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ServerLink {

    public static final String CHANNEL = "advancedchat:v1";
    public static final int MAX_LENGTH = 512 * 1024;

    private static final int MAX_PER_SECOND = 20;

    private final Receiver receiver;
    private final InstantSource clock;
    private final Consumer<String> problems;
    private @Nullable Instant second;
    private int received;

    public ServerLink(
            @NotNull Receiver receiver,
            @NotNull InstantSource clock,
            @NotNull Consumer<String> problems
    ) {
        this.receiver = receiver;
        this.clock = clock;
        this.problems = problems;
    }

    public void receive(@NotNull String message) {
        if (isTooMuch()) return;

        try {
            JsonObject json = JsonParser.parseString(message).getAsJsonObject();
            switch (new Fields(json).text("type", 32)) {
                case "config" -> receiver.receive(read(json));
                case "no_config" -> receiver.receiveNothing();
                default -> {
                }
            }
        } catch (RuntimeException exception) {
            problems.accept(String.valueOf(exception.getMessage()));
        }
    }

    private ServerConfig read(JsonObject json) {
        ConfigReader reader = new ConfigReader();
        ServerConfig config = reader.read(json);
        List<String> leftOut = reader.leftOut();
        if (!leftOut.isEmpty()) {
            problems.accept("Left out " + leftOut.size() + " parts of the setup, the first one: " + leftOut.getFirst());
        }
        return config;
    }

    private boolean isTooMuch() {
        Instant now = clock.instant();
        if (second == null || !now.isBefore(second.plusSeconds(1))) {
            second = now;
            received = 0;
        }
        received++;
        if (received == MAX_PER_SECOND + 1) problems.accept("More than " + MAX_PER_SECOND + " messages per second");
        return received > MAX_PER_SECOND;
    }

    public interface Receiver {

        /** The server says which configuration is meant for this player. */
        void receive(@NotNull ServerConfig config);

        /** The server has nothing for this player any more. */
        void receiveNothing();

    }

}
