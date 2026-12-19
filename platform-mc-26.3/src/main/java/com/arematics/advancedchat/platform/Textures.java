package com.arematics.advancedchat.platform;

import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;

/** Everything a canvas draws that is made while the game runs. */
public record Textures(@NotNull PlayerHeads heads, @NotNull RoundCorners corners, @NotNull Pictures pictures) {

    public static @NotNull Textures create(@NotNull Minecraft minecraft) {
        return new Textures(new PlayerHeads(minecraft), new RoundCorners(minecraft), new Pictures(minecraft));
    }

}
