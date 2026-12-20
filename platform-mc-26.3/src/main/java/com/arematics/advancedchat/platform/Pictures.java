package com.arematics.advancedchat.platform;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.SequencedMap;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.PictureScaler;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/**
 * Loads pictures when they are drawn, in exactly the size they have on the screen. Only the last few stay, since every
 * server may bring its own ones.
 */
public class Pictures {

    /** More than a list of servers shows at once, otherwise its icons would be loaded again for every frame. */
    private static final int MAX_KEPT = 24;

    private final Minecraft minecraft;
    private final SequencedMap<Key, Loaded> loaded = new LinkedHashMap<>(8, 0.75f, true);
    private int nextId;

    public Pictures(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    void draw(@NotNull GuiGraphicsExtractor graphics, @NotNull Picture picture, int x, int y, int width, int height) {
        int scale = minecraft.getWindow().getGuiScale();
        // Small pictures keep their hard pixels, like everything in the game
        Key key = new Key(
                picture, Math.min(width * scale, picture.width()), Math.min(height * scale, picture.height())
        );
        Loaded texture = loaded.get(key);
        if (texture == null) texture = load(key);
        if (texture.isBroken) return;

        graphics.blit(
                RenderPipelines.GUI_TEXTURED, texture.id, x, y, 0, 0, width, height,
                key.width, key.height, key.width, key.height
        );
    }

    private Loaded load(Key key) {
        if (loaded.size() >= MAX_KEPT) {
            Loaded oldest = loaded.pollFirstEntry().getValue();
            if (!oldest.isBroken) minecraft.getTextureManager().release(oldest.id);
        }
        Identifier id = Identifier.fromNamespaceAndPath("advancedchat-next", "picture/" + nextId++);
        Loaded texture = new Loaded(id, !register(id, key));
        loaded.put(key, texture);
        return texture;
    }

    private boolean register(Identifier id, Key key) {
        try (NativeImage original = NativeImage.read(key.picture.png())) {
            int[] pixels = PictureScaler.scale(
                    original.getPixels(), original.getWidth(), original.getHeight(), key.width, key.height
            );
            NativeImage image = new NativeImage(key.width, key.height, false);
            for (int index = 0; index < pixels.length; index++) {
                image.setPixel(index % key.width, index / key.width, pixels[index]);
            }
            minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return true;
        } catch (IOException | RuntimeException exception) {
            // The beginning was fine, but the rest of the file is damaged
            return false;
        }
    }

    /** @param width in pixels of the screen, not of the GUI */
    private record Key(Picture picture, int width, int height) {

    }

    private record Loaded(Identifier id, boolean isBroken) {

    }

}
