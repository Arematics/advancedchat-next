package com.arematics.advancedchat.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.server.ServerSetup.Rule;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Players are only their names here. */
class ChatServerTest implements Players<String>, ServerCommand.Answer {

    private final Set<String> team = new HashSet<>();
    private final List<String> sent = new ArrayList<>();
    private final List<String> answers = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private final ChatServer<String> chat = new ChatServer<>(this, problems::add);
    private final ServerCommand<String> command = new ServerCommand<>(chat, this);

    @BeforeEach
    void start() {
        chat.setSetup(setup("1"));
    }

    @Test
    void onlyPlayersWithTheModGetSomething() {
        chat.refresh("Ben");
        assertEquals(List.of(), sent);
        assertFalse(chat.hasMod("Ben"));

        chat.connect("Anna");
        chat.connect("Anna");
        assertEquals(List.of("Anna player 1"), sent);
        assertTrue(chat.hasMod("Anna"));
    }

    @Test
    void everythingIsToldAgainAfterANewConnection() {
        chat.connect("Anna");
        chat.disconnect("Anna");
        assertFalse(chat.hasMod("Anna"));
        chat.refresh("Anna");
        assertEquals(1, sent.size());
        chat.connect("Anna");
        assertEquals(List.of("Anna player 1", "Anna player 1"), sent);
    }

    @Test
    void changingTheServerBehindAProxyTellsNothingNew() {
        chat.pause("Anna");
        chat.connect("Anna");
        chat.pause("Anna");
        assertTrue(chat.hasMod("Anna"));
        chat.connect("Anna");
        assertEquals(1, sent.size());

        chat.pause("Anna");
        chat.setSetup(setup("2"));
        assertEquals(1, sent.size());
        chat.connect("Anna");
        assertEquals("Anna player 2", sent.getLast());
    }

    @Test
    void onlyChangesAreSent() {
        chat.connect("Anna");
        chat.refresh("Anna");
        team.add("Anna");
        chat.refresh("Anna");
        chat.setSetup(setup("1"));
        chat.setSetup(setup("2"));
        chat.setChooser(player -> null);
        chat.setChooser(player -> "missing");
        chat.setChooser(null);
        assertEquals(List.of("Anna player 1", "Anna team 1", "Anna team 2", "Anna no_config", "Anna team 2"), sent);
    }

    @Test
    void tooLargeSetupsAreNotSent() {
        chat.setSetup(setup("x".repeat(ServerLink.MAX_LENGTH)));
        chat.connect("Anna");
        assertEquals(List.of(), sent);
        assertEquals(1, problems.size());
    }

    @Test
    void theCommandAnswers() {
        chat.connect("Anna");
        assertFalse(run(null));
        assertFalse(run(null, "nonsense"));
        assertTrue(run(null, "status"));
        assertTrue(answers.contains("Anna: player"));

        answers.clear();
        run(null, "refresh");
        run("Ben", "refresh");
        run(null, "refresh", "Nobody");
        assertEquals(List.of("!This player is not online", "!Ben does not use the mod",
                             "!This player is not online"), answers);
        team.add("Anna");
        run(null, "refresh", "anna");
        assertEquals("Anna team 1", sent.getLast());

        answers.clear();
        run(null, "reload");
        assertEquals(List.of("reload"), answers);
    }

    @Test
    void aReloadWithMistakesChangesNothing() {
        chat.connect("Anna");
        command.reload(null, List.of("wrong"), answers::add);
        assertEquals(List.of("wrong", "Nothing was changed, please fix this first"), answers);
        assertEquals(1, sent.size());
        command.reload(setup("2"), List.of(), answers::add);
        assertEquals("Anna player 2", sent.getLast());
    }

    @Test
    void theCommandIsCompleted() {
        assertEquals(List.of("refresh", "reload", "status"), complete());
        assertEquals(List.of("refresh", "reload"), complete("RE"));
        assertEquals(List.of("Anna"), complete("refresh", "a"));
        assertEquals(List.of(), complete("status", ""));
        assertEquals(List.of(), complete("refresh", "Anna", ""));
    }

    @Test
    void statusWithoutASetup() {
        chat.setSetup(ServerSetup.EMPTY);
        chat.connect("Anna");
        assertEquals(List.of("Anna no_config"), sent);
        assertNull(chat.configOf("Anna"));
    }

    private boolean run(String self, String... args) {
        return command.run(args, self, this, () -> answers.add("reload"));
    }

    private List<String> complete(String... args) {
        return command.complete(args);
    }

    private static ServerSetup setup(String revision) {
        return new ServerSetup(
                List.of(new Rule("team", "team"), new Rule("player", "")),
                Map.of("team", config("team", revision), "player", config("player", revision))
        );
    }

    private static JsonObject config(String id, String revision) {
        JsonObject config = new JsonObject();
        config.addProperty("type", "config");
        config.addProperty("id", id);
        config.addProperty("revision", revision);
        return config;
    }

    @Override
    public @NotNull Collection<String> online() {
        return List.of("Anna", "Ben");
    }

    @Override
    public @NotNull UUID id(@NotNull String player) {
        return UUID.nameUUIDFromBytes(player.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public @NotNull String name(@NotNull String player) {
        return player;
    }

    @Override
    public boolean hasPermission(@NotNull String player, @NotNull String permission) {
        return team.contains(player);
    }

    @Override
    public void send(@NotNull String player, byte @NotNull [] message) {
        JsonObject json = JsonParser.parseString(new String(message, StandardCharsets.UTF_8)).getAsJsonObject();
        sent.add(player + " " + (json.has("id")
                ? json.get("id").getAsString() + " " + json.get("revision").getAsString()
                : json.get("type").getAsString()));
    }

    @Override
    public void say(@NotNull String text) {
        answers.add(text);
    }

    @Override
    public void fail(@NotNull String text) {
        answers.add("!" + text);
    }

}
