package com.arematics.advancedchat.platform;

import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.NotNull;

/**
 * Draws boxes with smooth corners. The corners are cut out of a circle that is made for the real pixels of the screen,
 * which looks the same on every GUI scale and needs only a few shapes per box.
 */
public class RoundCorners {

    private static final int SAMPLES = 4;

    private final Minecraft minecraft;
    private final Map<Integer, Identifier> circles = new HashMap<>();

    public RoundCorners(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    void draw(@NotNull GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int argb) {
        float scale = graphics.pose().m00() * minecraft.getWindow().getGuiScale();
        int right = Math.round(width * scale);
        int bottom = Math.round(height * scale);
        int corner = Math.min(Math.round(radius * scale), Math.min(right, bottom) / 2);
        if (corner < 1) {
            graphics.fill(x, y, x + width, y + height, argb);
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y).scale(1 / scale);
        Identifier circle = circles.computeIfAbsent(corner, this::createCircle);
        corner(graphics, circle, 0, 0, 0, 0, corner, argb);
        corner(graphics, circle, right - corner, 0, corner, 0, corner, argb);
        corner(graphics, circle, 0, bottom - corner, 0, corner, corner, argb);
        corner(graphics, circle, right - corner, bottom - corner, corner, corner, corner, argb);
        graphics.fill(corner, 0, right - corner, corner, argb);
        graphics.fill(0, corner, right, bottom - corner, argb);
        graphics.fill(corner, bottom - corner, right - corner, bottom, argb);
        graphics.pose().popMatrix();
    }

    private void corner(
            GuiGraphicsExtractor graphics,
            Identifier circle,
            int x,
            int y,
            int u,
            int v,
            int size,
            int argb
    ) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, circle, x, y, u, v, size, size, 2 * size, 2 * size, argb);
    }

    private Identifier createCircle(int radius) {
        NativeImage image = new NativeImage(2 * radius, 2 * radius, false);
        for (int x = 0; x < 2 * radius; x++) {
            for (int y = 0; y < 2 * radius; y++) {
                image.setPixel(x, y, ARGB.white(coverage(x - radius, y - radius, radius)));
            }
        }
        Identifier id = Identifier.fromNamespaceAndPath("advancedchat-next", "circle/" + radius);
        minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
        return id;
    }

    /** @return share of the pixel inside of the circle, so its edge is smooth */
    private float coverage(int x, int y, int radius) {
        int inside = 0;
        for (int sample = 0; sample < SAMPLES * SAMPLES; sample++) {
            double sampleX = x + (sample % SAMPLES + 0.5) / SAMPLES;
            double sampleY = y + (sample / SAMPLES + 0.5) / SAMPLES;
            if (sampleX * sampleX + sampleY * sampleY <= radius * radius) inside++;
        }
        return (float) inside / (SAMPLES * SAMPLES);
    }

}
