package com.arematics.advancedchat.paper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.server.ChatServer;
import com.arematics.advancedchat.server.ServerCommand;
import com.arematics.advancedchat.server.ServerSetup;
import com.arematics.advancedchat.server.SetupFiles;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

public class AdvancedChatPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        Server server = getServer();
        PaperPlayers players = new PaperPlayers(this);
        ChatServer<Player> chat = new ChatServer<>(players, getLogger()::warning);
        server.getMessenger().registerOutgoingPluginChannel(this, ServerLink.CHANNEL);
        server.getPluginManager().registerEvents(new ChatListener(chat), this);
        server.getServicesManager().register(
                AdvancedChatService.class, new ChatService(chat), this, ServicePriority.Normal
        );

        ServerCommand<Player> actions = new ServerCommand<>(chat, players);
        PluginCommand command = Objects.requireNonNull(getCommand("advancedchatserver"));
        command.setExecutor(new PaperCommand(actions, sender -> reload(actions, sender)));

        ServerSetup setup = readFirst();
        if (setup != null) chat.setSetup(setup);
        for (Player player : server.getOnlinePlayers()) {
            if (player.getListeningPluginChannels().contains(ServerLink.CHANNEL)) chat.connect(player);
        }
    }

    /** @return null if a file has a mistake */
    private @Nullable ServerSetup readFirst() {
        SetupFiles files = new SetupFiles(getDataPath(), getLogger()::warning);
        try {
            files.createExamples();
        } catch (IOException exception) {
            getLogger().log(Level.WARNING, "Could not create the examples", exception);
        }
        ServerSetup setup = files.readComplete();
        if (setup == null) {
            getLogger().severe("Players get nothing until this is fixed and reloaded with /acs reload");
        }
        return setup;
    }

    private void reload(ServerCommand<Player> actions, CommandSender sender) {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            List<String> problems = new ArrayList<>();
            ServerSetup setup = new SetupFiles(getDataPath(), problems::add).readComplete();
            getServer().getScheduler().runTask(this, () -> actions.reload(
                    setup, problems, text -> sender.sendMessage(Component.text(text))
            ));
        });
    }

}
