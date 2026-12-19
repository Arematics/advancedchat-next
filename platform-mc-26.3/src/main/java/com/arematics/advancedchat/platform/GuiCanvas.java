package com.arematics.advancedchat.platform;

import java.util.UUID;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Picture;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** Valid for one frame only. Uses the transformation that is active when it is created. */
public class GuiCanvas implements Canvas {

    private static final int TOOLTIP_WIDTH = 210;

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final TextConverter converter;
    private final Textures textures;
    private final Pointer pointer;
    private final ActiveTextCollector texts;
    private ActiveTextCollector.Parameters parameters;

    public GuiCanvas(
            @NotNull GuiGraphicsExtractor graphics,
            @NotNull Font font,
            @NotNull TextConverter converter,
            @NotNull Textures textures,
            @NotNull Pointer pointer
    ) {
        this.graphics = graphics;
        this.font = font;
        this.converter = converter;
        this.textures = textures;
        this.pointer = pointer;
        this.texts = pointer.active
                ? graphics.textRenderer(HoveredTextEffects.TOOLTIP_AND_CURSOR, insertionCursor())
                : graphics.textRenderer(HoveredTextEffects.NONE);
        this.parameters = texts.defaultParameters();
    }

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        graphics.fill(x, y, x + width, y + height, argb);
    }

    @Override
    public void text(@NotNull ChatText text, int x, int y, int argb) {
        ActiveTextCollector.Parameters faded = parameters.withOpacity(ARGB.alpha(argb) / 255f);
        texts.accept(TextAlignment.LEFT, x, y, faded, converter.toComponent(text, argb));
    }

    @Override
    public void label(@NotNull String text, int x, int y, int argb) {
        ActiveTextCollector.Parameters faded = parameters.withOpacity(ARGB.alpha(argb) / 255f);
        Style style = Style.EMPTY.withColor(argb & 0xFFFFFF).withoutShadow();
        texts.accept(TextAlignment.LEFT, x, y, faded, Component.literal(text).withStyle(style));
    }

    @Override
    public void indicator(@NotNull NativeHandle indicator, int x, int y, int width, int height, float opacity) {
        if (!(indicator instanceof NativeIndicator(GuiMessageTag tag))) return;

        graphics.fill(x, y, x + width, y + height, ARGB.color(opacity, tag.indicatorColor()));
        if (tag.text() == null || !pointer.active || !isPointedAt(x, y, width, height)) return;

        graphics.setTooltipForNextFrame(font, font.split(tag.text(), TOOLTIP_WIDTH), pointer.x, pointer.y);
    }

    @Override
    public void box(int x, int y, int width, int height, int radius, int argb) {
        textures.corners().draw(graphics, x, y, width, height, radius, argb);
    }

    @Override
    public void picture(@NotNull Picture picture, int x, int y, int width, int height) {
        textures.pictures().draw(graphics, picture, x, y, width, height);
    }

    @Override
    public void head(@NotNull UUID player, int x, int y, int size, float opacity) {
        textures.heads().draw(graphics, player, x, y, size, opacity);
    }

    @Override
    public void layer(double x, double y, double scale, boolean pointed, @NotNull Consumer<Canvas> drawing) {
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate((float) x, (float) y).scale((float) scale, (float) scale);
            drawing.accept(new GuiCanvas(graphics, font, converter, textures, pointed ? pointer : Pointer.NONE));
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @Override
    public void clipped(int x, int y, int width, int height, @NotNull Runnable drawing) {
        ActiveTextCollector.Parameters previous = parameters;
        graphics.enableScissor(x, y, x + width, y + height);
        parameters = previous.withScissor(x, x + width, y, y + height);
        try {
            drawing.run();
        } finally {
            parameters = previous;
            graphics.disableScissor();
        }
    }

    private boolean isPointedAt(int x, int y, int width, int height) {
        Vector2f local = graphics.pose().invert(new Matrix3x2f()).transformPosition(new Vector2f(pointer.x, pointer.y));
        return ActiveTextCollector.isPointInRectangle(local.x, local.y, x, y, x + width, y + height);
    }

    private Consumer<Style> insertionCursor() {
        return style -> {
            if (pointer.insertions && style.getInsertion() != null) graphics.requestCursor(CursorTypes.POINTING_HAND);
        };
    }

    /**
     * @param active     whether texts and indicators react to the mouse
     * @param insertions whether a click would insert text, such as a player name
     */
    public record Pointer(int x, int y, boolean active, boolean insertions) {

        public static final Pointer NONE = new Pointer(0, 0, false, false);

    }

}
