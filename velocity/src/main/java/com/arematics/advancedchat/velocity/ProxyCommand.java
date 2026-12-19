package com.arematics.advancedchat.velocity;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.server.ServerCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

class ProxyCommand implements SimpleCommand {

    private final ServerCommand<Player> command;
    private final Consumer<CommandSource> reloader;

    ProxyCommand(@NotNull ServerCommand<Player> command, @NotNull Consumer<CommandSource> reloader) {
        this.command = command;
        this.reloader = reloader;
    }

    @Override
    public void execute(@NotNull Invocation invocation) {
        CommandSource source = invocation.source();
        SourceAnswer answer = new SourceAnswer(source);
        Player self = source instanceof Player player ? player : null;
        boolean known = command.run(invocation.arguments(), self, answer, () -> reloader.accept(source));
        if (!known) answer.fail(ServerCommand.USAGE);
    }

    @Override
    public @NotNull List<String> suggest(@NotNull Invocation invocation) {
        return command.complete(invocation.arguments());
    }

    @Override
    public boolean hasPermission(@NotNull Invocation invocation) {
        return invocation.source().hasPermission(ServerCommand.PERMISSION);
    }

    private record SourceAnswer(CommandSource source) implements ServerCommand.Answer {

        @Override
        public void say(@NotNull String text) {
            source.sendMessage(Component.text(text));
        }

        @Override
        public void fail(@NotNull String text) {
            source.sendMessage(Component.text(text, NamedTextColor.RED));
        }

    }

}
