package com.arematics.advancedchat.paper;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.server.ServerCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

class PaperCommand implements TabExecutor {

    private final ServerCommand<Player> command;
    private final Consumer<CommandSender> reloader;

    PaperCommand(@NotNull ServerCommand<Player> command, @NotNull Consumer<CommandSender> reloader) {
        this.command = command;
        this.reloader = reloader;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command given,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {
        Player self = sender instanceof Player player ? player : null;
        return command.run(args, self, new SenderAnswer(sender), () -> reloader.accept(sender));
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command given,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {
        return command.complete(args);
    }

    private record SenderAnswer(CommandSender sender) implements ServerCommand.Answer {

        @Override
        public void say(@NotNull String text) {
            sender.sendMessage(Component.text(text));
        }

        @Override
        public void fail(@NotNull String text) {
            sender.sendMessage(Component.text(text, NamedTextColor.RED));
        }

    }

}
