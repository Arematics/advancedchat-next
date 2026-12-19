package com.arematics.advancedchat.server;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import com.arematics.advancedchat.core.server.ServerLink;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tells the mods of the players which configuration they get. Works with several threads, a proxy has no main thread.
 *
 * @param <P> a player
 */
public class ChatServer<P> {

    private static final JsonObject NO_CONFIG = new JsonObject();

    static {
        NO_CONFIG.addProperty("type", "no_config");
    }

    private final Players<P> players;
    private final Consumer<String> problems;
    private final Map<UUID, Connection> connections = new ConcurrentHashMap<>();
    private volatile ServerSetup setup = ServerSetup.EMPTY;
    private volatile @Nullable Function<P, String> chooser;

    public ChatServer(@NotNull Players<P> players, @NotNull Consumer<String> problems) {
        this.players = players;
        this.problems = problems;
    }

    /** Players whose configuration has changed get the new version. */
    public void setSetup(@NotNull ServerSetup setup) {
        this.setup = setup;
        refreshAll();
    }

    /** @param chooser returns the id of a configuration or null for none; null to use the permissions again */
    public void setChooser(@Nullable Function<P, String> chooser) {
        this.chooser = chooser;
        refreshAll();
    }

    /** The mod has told that it knows the channel. Only what it does not know yet is sent. */
    public void connect(@NotNull P player) {
        Connection connection = connections.computeIfAbsent(players.id(player), id -> new Connection());
        synchronized (connection) {
            connection.setPaused(false);
            refresh(player);
        }
    }

    /** Nothing arrives while a player changes the server behind a proxy. Changes are sent with the next connect. */
    public void pause(@NotNull P player) {
        Connection connection = connections.get(players.id(player));
        if (connection == null) return;

        synchronized (connection) {
            connection.setPaused(true);
        }
    }

    /** Forgets what the player was told. */
    public void disconnect(@NotNull P player) {
        connections.remove(players.id(player));
    }

    public boolean hasMod(@NotNull P player) {
        return connections.containsKey(players.id(player));
    }

    /** Chooses again and tells the player if the result is different. */
    public void refresh(@NotNull P player) {
        Connection connection = connections.get(players.id(player));
        if (connection == null) return;

        // Otherwise an older choice could arrive last
        synchronized (connection) {
            if (connection.isPaused()) return;

            JsonObject config = choose(player);
            if (connection.setConfig(config)) send(player, config == null ? NO_CONFIG : config);
        }
    }

    @NotNull ServerSetup setup() {
        return setup;
    }

    /** @return id of the configuration the player was offered, or null for none */
    @Nullable String configOf(@NotNull P player) {
        Connection connection = connections.get(players.id(player));
        JsonObject config = connection == null ? null : connection.config();
        return config == null ? null : config.get("id").getAsString();
    }

    private void refreshAll() {
        players.online().forEach(this::refresh);
    }

    private @Nullable JsonObject choose(P player) {
        ServerSetup current = setup;
        Function<P, String> given = chooser;
        String id = given == null
                ? current.choose(permission -> players.hasPermission(player, permission))
                : given.apply(player);
        return id == null ? null : current.configs().get(id);
    }

    private void send(P player, JsonObject message) {
        byte[] bytes = message.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > ServerLink.MAX_LENGTH) {
            problems.accept("Setup is too large: " + bytes.length + " bytes");
            return;
        }
        players.send(player, bytes);
    }

}
