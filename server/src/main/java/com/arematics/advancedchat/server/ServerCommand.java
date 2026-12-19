package com.arematics.advancedchat.server;

import java.util.List;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What the command does, without the parts that are different on a server and a proxy.
 *
 * @param <P> a player
 */
public class ServerCommand<P> {

    public static final String PERMISSION = "advancedchat.admin";
    public static final String USAGE = "/acs <reload|refresh|status>";

    private static final List<String> ACTIONS = List.of("reload", "refresh", "status");

    private final ChatServer<P> chat;
    private final Players<P> players;

    public ServerCommand(@NotNull ChatServer<P> chat, @NotNull Players<P> players) {
        this.chat = chat;
        this.players = players;
    }

    /**
     * @param self     the player who uses the command, or null for the console
     * @param reloader reads the files again
     * @return false if the command is wrong
     */
    public boolean run(
            @NotNull String @NotNull [] args,
            @Nullable P self,
            @NotNull Answer answer,
            @NotNull Runnable reloader
    ) {
        String action = args.length == 0 ? "" : args[0];
        switch (action) {
            case "reload" -> reloader.run();
            case "status" -> showStatus(answer);
            case "refresh" -> refresh(args.length > 1 ? find(args[1]) : self, answer);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Uses the files if they are valid. */
    public void reload(@Nullable ServerSetup setup, @NotNull List<String> problems, @NotNull Consumer<String> answer) {
        problems.forEach(answer);
        if (setup == null) {
            answer.accept("Nothing was changed, please fix this first");
            return;
        }
        chat.setSetup(setup);
        answer.accept("Reloaded");
    }

    public @NotNull List<String> complete(@NotNull String @NotNull [] args) {
        List<String> options = switch (args.length) {
            case 0, 1 -> ACTIONS;
            case 2 -> args[0].equals("refresh") ? players.online().stream().map(players::name).toList() : List.of();
            default -> List.of();
        };
        String started = args.length == 0 ? "" : args[args.length - 1].toLowerCase();
        return options.stream().filter(option -> option.toLowerCase().startsWith(started)).sorted().toList();
    }

    private void showStatus(Answer answer) {
        answer.say("Setups: " + String.join(", ", chat.setup().configs().keySet()));
        players.online().stream().filter(chat::hasMod)
                .forEach(player -> answer.say(players.name(player) + ": " + chat.configOf(player)));
    }

    private void refresh(@Nullable P player, Answer answer) {
        if (player == null) {
            answer.fail("This player is not online");
            return;
        }
        if (!chat.hasMod(player)) {
            answer.fail(players.name(player) + " does not use the mod");
            return;
        }
        chat.refresh(player);
    }

    private @Nullable P find(String name) {
        for (P player : players.online()) {
            if (players.name(player).equalsIgnoreCase(name)) return player;
        }
        return null;
    }

    /** Shows a text to who used the command. */
    public interface Answer {

        void say(@NotNull String text);

        void fail(@NotNull String text);

    }

}
