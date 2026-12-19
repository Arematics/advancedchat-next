package com.arematics.advancedchat.paper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import com.arematics.advancedchat.core.server.ServerLink;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

public class AdvancedChatPlugin extends JavaPlugin {

    private static final List<String> EXAMPLES = List.of("configs/team.yml", "configs/player.yml");

    @Override
    public void onEnable() {
        createFiles();
        Server server = getServer();
        ChatServer chat = new ChatServer(this);
        server.getMessenger().registerOutgoingPluginChannel(this, ServerLink.CHANNEL);
        server.getPluginManager().registerEvents(chat, this);
        server.getServicesManager().register(AdvancedChatService.class, chat, this, ServicePriority.Normal);

        PluginCommand command = Objects.requireNonNull(getCommand("advancedchatserver"));
        command.setExecutor(new ServerCommand(server, chat, sender -> reload(chat, sender)));

        List<String> problems = new ArrayList<>();
        ServerSetup setup = read(problems);
        problems.forEach(getLogger()::warning);
        if (setup == null) {
            getLogger().severe("Players get nothing until this is fixed and reloaded with /acs reload");
        } else {
            chat.setSetup(setup);
        }
        for (Player player : server.getOnlinePlayers()) {
            if (player.getListeningPluginChannels().contains(ServerLink.CHANNEL)) chat.connect(player);
        }
    }

    /** Examples only come with the first start, so deleted ones stay away. */
    private void createFiles() {
        if (getDataPath().resolve("config.yml").toFile().exists()) return;

        saveDefaultConfig();
        EXAMPLES.forEach(example -> saveResource(example, false));
    }

    private void reload(ChatServer chat, CommandSender sender) {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            List<String> problems = new ArrayList<>();
            ServerSetup setup = read(problems);
            getServer().getScheduler().runTask(this, () -> {
                problems.forEach(problem -> sender.sendMessage(Component.text(problem)));
                if (setup == null) {
                    sender.sendMessage(Component.text("Nothing was changed, please fix this first"));
                    return;
                }
                chat.setSetup(setup);
                sender.sendMessage(Component.text("Reloaded"));
            });
        });
    }

    /** @return null if a file could not be read */
    private @Nullable ServerSetup read(List<String> problems) {
        SetupFiles files = new SetupFiles(getDataPath(), problems::add);
        try {
            ServerSetup setup = files.read();
            return files.hasFailed() ? null : setup;
        } catch (IOException exception) {
            getLogger().log(Level.SEVERE, "Could not read the files", exception);
            problems.add("Could not read the files, see the log");
            return null;
        }
    }

}
