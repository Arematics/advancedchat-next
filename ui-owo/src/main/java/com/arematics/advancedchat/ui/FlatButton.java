package com.arematics.advancedchat.ui;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

class FlatButton extends ButtonComponent {

    private static final int PADDING = 7;
    private static final int MARK_WIDTH = 2;
    private static final int MARK_HEIGHT = 8;

    private final Theme theme;
    private final Look look;
    /** Pixels that the box reaches into a neighbor, so the corners at this side are not round. */
    private int hiddenLeft;
    private int hiddenRight;
    private final Glide pointed = new Glide(false);

    FlatButton(
            @NotNull Theme theme,
            @NotNull Look look,
            @NotNull Component text,
            @NotNull Consumer<ButtonComponent> onPress
    ) {
        super(text, onPress);
        this.theme = theme;
        this.look = look;
        Sizing width = isPage() ? Sizing.fill(100) : Sizing.fixed(font().width(text) + 2 * PADDING);
        sizing(width, Sizing.fixed(Theme.CONTROL_HEIGHT));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int color = Glide.mix(pointed.towards(isHovered), color(), pointedColor());
        drawBox(graphics, color);
        if (look == Look.OPEN_PAGE) {
            int top = getY() + (height - MARK_HEIGHT) / 2;
            theme.box(graphics, getX() + 1, top, MARK_WIDTH, MARK_HEIGHT, 1, theme.look().accent());
        }
        drawText(graphics);
    }

    /** Makes two buttons look like one that is split. */
    static void join(@NotNull FlatButton left, @NotNull FlatButton right) {
        left.hiddenRight = Theme.RADIUS;
        right.hiddenLeft = Theme.RADIUS;
    }

    private void drawBox(GuiGraphicsExtractor graphics, int color) {
        int boxWidth = width + hiddenLeft + hiddenRight;
        if (boxWidth == width) {
            theme.box(graphics, getX(), getY(), width, height, Theme.RADIUS, color);
            return;
        }

        graphics.enableScissor(getX(), getY(), getX() + width, getY() + height);
        theme.box(graphics, getX() - hiddenLeft, getY(), boxWidth, height, Theme.RADIUS, color);
        graphics.disableScissor();
    }

    void drawText(@NotNull GuiGraphicsExtractor graphics) {
        int free = width - font().width(getMessage());
        int left = getX() + (isPage() ? PADDING : free / 2);
        graphics.text(font(), getMessage(), left, textTop(), textColor(), false);
    }

    int textTop() {
        return getY() + (height - Theme.TEXT_HEIGHT) / 2;
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    private boolean isPage() {
        return look == Look.PAGE || look == Look.OPEN_PAGE;
    }

    private int color() {
        return switch (look) {
            case NORMAL, OPEN_PAGE -> theme.look().control();
            case MAIN -> theme.look().accent();
            case DANGER -> Palette.DANGER_CONTROL;
            // Transparent, but not black, otherwise the color would get darker on the way
            case QUIET, PAGE -> theme.look().control() & 0xFFFFFF;
        };
    }

    private int pointedColor() {
        return switch (look) {
            case MAIN -> theme.look().pointedAccent();
            case DANGER -> Palette.DANGER_POINTED;
            case PAGE -> theme.look().card();
            case NORMAL, QUIET, OPEN_PAGE -> theme.look().controlPointed();
        };
    }

    private int textColor() {
        return switch (look) {
            case MAIN -> theme.look().onAccent();
            case DANGER -> Palette.DANGER;
            case QUIET, PAGE -> Palette.MUTED_TEXT;
            case NORMAL, OPEN_PAGE -> Palette.TEXT;
        };
    }

}
