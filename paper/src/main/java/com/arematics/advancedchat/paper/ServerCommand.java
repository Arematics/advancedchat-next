package com.arematics.advancedchat.paper;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

class ServerCommand implements TabExecutor {

    private static final List<String> ACTIONS = List.of("reload", "refresh", "status");

    private final Server server;
    private final ChatServer chat;
    private final Reloader reloader;

    ServerCommand(@NotNull Server server, @NotNull ChatServer chat, @NotNull Reloader reloader) {
        this.server = server;
        this.chat = chat;
        this.reloader = reloader;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {
        String action = args.length == 0 ? "" : args[0];
        switch (action) {
            case "reload" -> reloader.reload(sender);
            case "status" -> showStatus(sender);
            case "refresh" -> {
                Player player = player(sender, args);
                if (player != null) chat.refresh(player);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {
        List<String> players = server.getOnlinePlayers().stream().map(Player::getName).toList();
        List<String> options = switch (args.length) {
            case 1 -> ACTIONS;
            case 2 -> args[0].equals("refresh") ? players : List.of();
            default -> List.of();
        };
        String started = args[args.length - 1].toLowerCase();
        return options.stream().filter(option -> option.toLowerCase().startsWith(started)).sorted().toList();
    }

    private void showStatus(CommandSender sender) {
        sender.sendMessage(Component.text("Setups: " + String.join(", ", chat.setup().configs().keySet())));
        server.getOnlinePlayers().stream().filter(chat::hasMod).forEach(player -> sender.sendMessage(
                Component.text(player.getName() + ": " + chat.configOf(player))
        ));
    }

    /** @return null if there is no such player with the mod, the sender knows already */
    private @Nullable Player player(CommandSender sender, String[] args) {
        Player player = args.length > 1 ? server.getPlayerExact(args[1]) : null;
        if (args.length <= 1 && sender instanceof Player self) player = self;
        if (player == null) {
            fail(sender, "This player is not online");
            return null;
        }
        if (!chat.hasMod(player)) {
            fail(sender, player.getName() + " does not use the mod");
            return null;
        }
        return player;
    }

    private void fail(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.RED));
    }

    interface Reloader {

        void reload(@NotNull CommandSender sender);

    }

}
