package com.arematics.advancedchat.platform;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.SequencedMap;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.PictureScaler;
import com.arematics.advancedchat.platform.version.GameTexture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Pictures {

    private static final int MAX_KEPT = 24;

    private final Minecraft minecraft;
    private final SequencedMap<Key, Optional<GameTexture>> loaded = new LinkedHashMap<>(8, 0.75f, true);
    private int nextId;

    public Pictures(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    void draw(@NotNull GuiGraphicsExtractor graphics, @NotNull Picture picture, int x, int y, int width, int height) {
        int scale = minecraft.getWindow().getGuiScale();
        Key key = new Key(
                picture, Math.min(width * scale, picture.width()), Math.min(height * scale, picture.height())
        );
        Optional<GameTexture> texture = loaded.get(key);
        if (texture == null) texture = load(key);
        texture.ifPresent(found -> found.draw(graphics, x, y, width, height));
    }

    private Optional<GameTexture> load(Key key) {
        if (loaded.size() >= MAX_KEPT) loaded.pollFirstEntry().getValue().ifPresent(GameTexture::close);
        Optional<GameTexture> texture = Optional.ofNullable(read(key));
        loaded.put(key, texture);
        return texture;
    }

    private @Nullable GameTexture read(Key key) {
        try (NativeImage original = NativeImage.read(key.picture.png())) {
            int[] pixels = PictureScaler.scale(
                    original.getPixels(), original.getWidth(), original.getHeight(), key.width, key.height
            );
            NativeImage image = new NativeImage(key.width, key.height, false);
            for (int index = 0; index < pixels.length; index++) {
                image.setPixel(index % key.width, index / key.width, pixels[index]);
            }
            Identifier id = Identifier.fromNamespaceAndPath("advancedchat-next", "picture/" + nextId++);
            return new GameTexture(minecraft, id, image);
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    private record Key(Picture picture, int width, int height) {

    }

}
