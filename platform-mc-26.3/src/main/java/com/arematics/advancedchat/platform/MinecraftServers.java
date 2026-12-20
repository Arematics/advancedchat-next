package com.arematics.advancedchat.platform;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.platform.Servers;
import com.arematics.advancedchat.api.ui.Picture;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MinecraftServers implements Servers {

    private final Minecraft minecraft;

    public MinecraftServers(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public @NotNull List<Server> list() {
        ServerList saved = new ServerList(minecraft);
        saved.load();
        return IntStream.range(0, saved.size()).mapToObj(saved::get).map(this::convert).toList();
    }

    private Server convert(ServerData server) {
        String name = Objects.requireNonNullElse(ChatFormatting.stripFormatting(server.name), "");
        return new Server(name, server.ip, iconOf(server));
    }

    private @Nullable Picture iconOf(ServerData server) {
        byte[] icon = server.getIconBytes();
        if (icon == null) return null;

        try {
            return new Picture(icon);
        } catch (IllegalArgumentException exception) {
            // It comes from the server, so it can be anything
            return null;
        }
    }

}
