package com.arematics.advancedchat.paper.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import com.arematics.advancedchat.paper.AdvancedChatService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

/** Uses the service like another plugin would. The test in the client runs the steps as commands. */
public class TestPlugin extends JavaPlugin {

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {
        Player player = (Player) sender;
        switch (args[0]) {
            case "edit" -> edit(player, args[1], words(args[2]), words(args[3]));
            case "team" -> {
                player.addAttachment(this, "advancedchat.config.team", true);
                service().refresh(player);
            }
            case "choose" -> {
                service().setChooser(anyone -> args[1]);
                player.sendMessage("chosen " + args[1]);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The player reloads, so the result is shown in the chat. */
    private void edit(Player player, String name, String before, String after) {
        Path folder = getDataPath().resolveSibling("AdvancedChatNext");
        Path file = folder.resolve(name);
        try (InputStream logo = Objects.requireNonNull(getResource("logo.png"))) {
            Files.copy(logo, folder.resolve("logo.png"), StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(file, Files.readString(file).replace(before, after));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        player.addAttachment(this, "advancedchat.admin", true);
        player.performCommand("acs reload");
    }

    /** An argument cannot contain spaces. */
    private static String words(String argument) {
        return argument.replace(":.", ": ");
    }

    private AdvancedChatService service() {
        return Objects.requireNonNull(getServer().getServicesManager().load(AdvancedChatService.class));
    }

}
