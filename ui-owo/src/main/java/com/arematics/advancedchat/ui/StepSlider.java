package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.ui.Palette;
import io.wispforest.owo.ui.component.DiscreteSliderComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Slider for whole numbers with a fixed distance. */
class StepSlider extends DiscreteSliderComponent {

    private static final int TRACK_HEIGHT = 4;
    private static final int KNOB = 8;
    static final int VALUE_GAP = 6;

    private final Theme theme;
    private final int minimum;
    private final int step;

    StepSlider(@NotNull Theme theme, int width, int min, int max, int step, int value) {
        super(Sizing.fixed(width), 0, (max - min) / step);
        this.theme = theme;
        this.minimum = min;
        this.step = step;
        setFromDiscreteValue((value - min) / step);
        message(ignored -> Component.literal(Integer.toString(steppedValue())));
    }

    int steppedValue() {
        return minimum + (int) discreteValue() * step;
    }

    /** The value stands in front of the track, so it is never hidden by the knob. */
    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        Font font = Minecraft.getInstance().font;
        int textTop = getY() + (height - Theme.TEXT_HEIGHT) / 2;
        graphics.text(font, getMessage(), getX() - VALUE_GAP - font.width(getMessage()), textTop, Palette.TEXT, false);

        int top = getY() + (height - TRACK_HEIGHT) / 2;
        int knob = getX() + (int) (value * (width - KNOB));
        theme.box(graphics, getX(), top, width, TRACK_HEIGHT, TRACK_HEIGHT / 2, theme.look().control());
        theme.box(graphics, getX(), top, knob - getX() + KNOB / 2, TRACK_HEIGHT, TRACK_HEIGHT / 2, theme.look().accent());
        theme.box(graphics, knob, getY() + (height - KNOB) / 2, KNOB, KNOB, KNOB / 2, isHovered ? 0xFFFFFFFF : Palette.TEXT);
        handleCursor(graphics);
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double amount) {
        // Scrolling through a list must not change the values in it
        return false;
    }

}
