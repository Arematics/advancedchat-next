package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.ui.UiPlatform;
import org.jetbrains.annotations.NotNull;

class Glide {

    private static final float MILLIS = 120;

    private final UiPlatform platform;
    private float progress;
    private long last;

    Glide(@NotNull UiPlatform platform, boolean on) {
        this.platform = platform;
        progress = on ? 1 : 0;
        last = platform.millis();
    }

    float towards(boolean on) {
        long now = platform.millis();
        float step = (now - last) / MILLIS;
        last = now;
        progress = Math.clamp(progress + (on ? step : -step), 0, 1);
        return progress;
    }

}
