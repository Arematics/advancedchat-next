package com.arematics.advancedchat.velocity;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.server.ChatServer;
import com.arematics.advancedchat.server.ServerCommand;
import com.arematics.advancedchat.server.ServerSetup;
import com.arematics.advancedchat.server.SetupFiles;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.PlayerChannelRegisterEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class AdvancedChatPlugin implements AdvancedChatProxy {

    private static final ChannelIdentifier CHANNEL = MinecraftChannelIdentifier.from(ServerLink.CHANNEL);

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path folder;
    private final ChatServer<Player> chat;
    private final ServerCommand<Player> actions;
    private final AtomicBoolean warned = new AtomicBoolean();

    @Inject
    public AdvancedChatPlugin(
            @NotNull ProxyServer proxy,
            @NotNull Logger logger,
            @NotNull @DataDirectory Path folder
    ) {
        this.proxy = proxy;
        this.logger = logger;
        this.folder = folder;
        ProxyPlayers players = new ProxyPlayers(proxy, CHANNEL);
        this.chat = new ChatServer<>(players, logger::warn);
        this.actions = new ServerCommand<>(chat, players);
    }

    @Subscribe
    public void onStart(ProxyInitializeEvent event) {
        proxy.getChannelRegistrar().register(CHANNEL);
        CommandManager commands = proxy.getCommandManager();
        commands.register(
                commands.metaBuilder("advancedchatserver").aliases("acs").plugin(this).build(),
                new ProxyCommand(actions, this::reload)
        );

        SetupFiles files = new SetupFiles(folder, logger::warn);
        try {
            files.createExamples();
        } catch (IOException exception) {
            logger.warn("Could not create the examples", exception);
        }
        ServerSetup setup = files.readComplete();
        if (setup == null) {
            logger.error("Players get nothing until this is fixed and reloaded with /acs reload");
            return;
        }
        chat.setSetup(setup);
    }

    /** The mod tells which channels it knows when the player arrives, also on every other server. */
    @Subscribe
    public void onChannel(PlayerChannelRegisterEvent event) {
        if (event.getChannels().contains(CHANNEL)) chat.connect(event.getPlayer());
    }

    @Subscribe
    public void onServer(ServerConnectedEvent event) {
        chat.pause(event.getPlayer());
    }

    @Subscribe
    public void onQuit(DisconnectEvent event) {
        chat.disconnect(event.getPlayer());
    }

    /** The whole network is one server for the mod, so only the setups of the proxy count. */
    @Subscribe
    public void onMessage(PluginMessageEvent event) {
        if (!event.getIdentifier().equals(CHANNEL)) return;

        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (event.getSource() instanceof Player || warned.getAndSet(true)) return;

        logger.warn("A server behind this proxy has the plugin as well. Its setups are ignored, remove it there");
    }

    @Override
    public boolean hasMod(@NotNull Player player) {
        return chat.hasMod(player);
    }

    @Override
    public void setChooser(@Nullable ConfigChooser chooser) {
        chat.setChooser(chooser == null ? null : chooser::choose);
    }

    @Override
    public void refresh(@NotNull Player player) {
        chat.refresh(player);
    }

    /** Commands do not run on a thread of the network, so reading files here is fine. */
    private void reload(CommandSource source) {
        List<String> problems = new ArrayList<>();
        ServerSetup setup = new SetupFiles(folder, problems::add).readComplete();
        actions.reload(setup, problems, text -> source.sendMessage(Component.text(text)));
    }

}
