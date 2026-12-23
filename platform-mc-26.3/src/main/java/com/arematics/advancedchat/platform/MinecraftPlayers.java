package com.arematics.advancedchat.platform;

import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Players;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MinecraftPlayers implements Players {

    private static final Pattern PRIVATE_MESSAGE =
            Pattern.compile("/(?:\\w+:)?(?:msg|tell|w|m|pm|dm|whisper|message) ([.*+]?\\w{1,32}) *");

    private final Minecraft minecraft;

    public MinecraftPlayers(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public @NotNull String ownName() {
        return minecraft.getUser().getName();
    }

    @Override
    public @Nullable Sender online(@NotNull String name) {
        ClientPacketListener connection = minecraft.getConnection();
        PlayerInfo player = connection == null ? null : connection.getPlayerInfo(name);
        if (player == null) return null;

        GameProfile profile = player.getProfile();
        return new Sender(profile.id(), profile.name());
    }

    @Override
    public @NotNull Collection<String> names() {
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null) return List.of();

        return connection.getListedOnlinePlayers().stream().map(player -> player.getProfile().name()).toList();
    }

    @Override
    public @Nullable Sender linked(@NotNull NativeHandle handle) {
        if (!(handle instanceof NativeStyle(Style style))) return null;

        if (style.getClickEvent() instanceof ClickEvent.SuggestCommand(String command)) {
            Matcher matcher = PRIVATE_MESSAGE.matcher(command);
            if (matcher.matches()) return known(matcher.group(1));
        }
        if (style.getHoverEvent() instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo entity)
            && entity.type == EntityTypes.PLAYER && entity.name.isPresent()) {
            ClientPacketListener connection = minecraft.getConnection();
            PlayerInfo player = connection == null ? null : connection.getPlayerInfo(entity.uuid);
            // The name shown may be a nickname nobody can write to
            String name = player == null ? entity.name.get().getString() : player.getProfile().name();
            return new Sender(entity.uuid, name);
        }
        return style.getInsertion() == null ? null : online(style.getInsertion());
    }

    private Sender known(String name) {
        Sender online = online(name);
        return online == null ? new Sender(null, name) : online;
    }

}
