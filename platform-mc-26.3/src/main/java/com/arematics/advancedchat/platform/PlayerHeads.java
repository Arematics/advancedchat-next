package com.arematics.advancedchat.platform;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.NotNull;

/** Heads of players. They are kept after a player has left, since their messages are still there. */
public class PlayerHeads {

    private static final int MAX_KEPT = 1000;

    private final Minecraft minecraft;
    private final Map<UUID, PlayerInfo> seen = new LinkedHashMap<>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, PlayerInfo> eldest) {
            return size() > MAX_KEPT;
        }

    };

    public PlayerHeads(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    void draw(@NotNull GuiGraphicsExtractor graphics, @NotNull UUID player, int x, int y, int size, float opacity) {
        PlayerInfo info = find(player);
        int color = ARGB.white(opacity);
        if (info == null) {
            PlayerFaceExtractor.extractRenderState(graphics, DefaultPlayerSkin.get(player), x, y, size, color);
            return;
        }
        Identifier texture = info.getSkin().body().texturePath();
        PlayerFaceExtractor.extractRenderState(graphics, texture, x, y, size, info.showHat(), false, color);
    }

    /** The newest entry counts, a player can come back with another skin. */
    private PlayerInfo find(UUID player) {
        ClientPacketListener connection = minecraft.getConnection();
        PlayerInfo current = connection == null ? null : connection.getPlayerInfo(player);
        if (current == null && connection != null) current = connection.getSeenPlayers().get(player);
        if (current == null) return seen.get(player);

        seen.put(player, current);
        return current;
    }

}
