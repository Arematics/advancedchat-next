package com.arematics.advancedchat.ui;

import io.wispforest.owo.ui.component.DiscreteSliderComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.network.chat.Component;

/** Slider for whole numbers with a fixed distance. */
class StepSlider extends DiscreteSliderComponent {

    private final int minimum;
    private final int step;

    StepSlider(int width, int min, int max, int step, int value) {
        super(Sizing.fixed(width), 0, (max - min) / step);
        this.minimum = min;
        this.step = step;
        setFromDiscreteValue((value - min) / step);
        message(ignored -> Component.literal(Integer.toString(steppedValue())));
    }

    int steppedValue() {
        return minimum + (int) discreteValue() * step;
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double amount) {
        // Scrolling through a list must not change the values in it
        return false;
    }

}
