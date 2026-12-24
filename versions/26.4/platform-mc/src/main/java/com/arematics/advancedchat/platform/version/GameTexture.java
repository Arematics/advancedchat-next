package com.arematics.advancedchat.platform.version;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** A picture on the graphics card that did not come from a resource pack. */
public class GameTexture implements AutoCloseable {

    private final Minecraft minecraft;
    private final Identifier id;
    private final int width;
    private final int height;
    private final TextureResources texture;

    /** Takes over the image, nobody else may use or close it afterwards. */
    public GameTexture(@NotNull Minecraft minecraft, @NotNull Identifier id, @NotNull NativeImage image) {
        this.minecraft = minecraft;
        this.id = id;
        this.width = image.getWidth();
        this.height = image.getHeight();
        try (image) {
            this.texture = TextureResources.from2dImage(id::toString, image);
        }
        minecraft.getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
    }

    public void draw(@NotNull GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blit(
                GuiPipeline.TEXTURED, id, x, y, 0, 0, width, height, this.width, this.height, this.width, this.height
        );
    }

    /** Draws a square part of it in its original size. */
    public void drawPart(@NotNull GuiGraphicsExtractor graphics, int x, int y, int u, int v, int size, int argb) {
        graphics.blit(GuiPipeline.TEXTURED, id, x, y, u, v, size, size, width, height, argb);
    }

    @Override
    public void close() {
        minecraft.getTextureManager().release(id);
        texture.close();
    }

}
