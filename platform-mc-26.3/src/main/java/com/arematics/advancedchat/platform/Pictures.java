package com.arematics.advancedchat.platform;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.SequencedMap;
import com.arematics.advancedchat.api.ui.Picture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** Loads pictures when they are drawn. Only the last few stay, since every server may bring its own ones. */
public class Pictures {

    private static final int MAX_KEPT = 4;

    private final Minecraft minecraft;
    private final SequencedMap<Picture, Loaded> loaded = new LinkedHashMap<>(8, 0.75f, true);
    private int nextId;

    public Pictures(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    void draw(@NotNull GuiGraphicsExtractor graphics, @NotNull Picture picture, int x, int y, int width, int height) {
        Loaded texture = loaded.get(picture);
        if (texture == null) texture = load(picture);
        if (texture.isBroken) return;

        graphics.blit(
                RenderPipelines.GUI_TEXTURED, texture.id, x, y, 0, 0, width, height,
                picture.width(), picture.height(), picture.width(), picture.height()
        );
    }

    private Loaded load(Picture picture) {
        if (loaded.size() >= MAX_KEPT) {
            Loaded oldest = loaded.pollFirstEntry().getValue();
            if (!oldest.isBroken) minecraft.getTextureManager().release(oldest.id);
        }
        Identifier id = Identifier.fromNamespaceAndPath("advancedchat-next", "picture/" + nextId++);
        Loaded texture = new Loaded(id, !register(id, picture));
        loaded.put(picture, texture);
        return texture;
    }

    private boolean register(Identifier id, Picture picture) {
        try {
            NativeImage image = NativeImage.read(picture.png());
            minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return true;
        } catch (IOException | RuntimeException exception) {
            // The beginning was fine, but the rest of the file is damaged
            return false;
        }
    }

    private record Loaded(Identifier id, boolean isBroken) {

    }

}
