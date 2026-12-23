package com.arematics.advancedchat.ui;

import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

class Glide {

    private static final float MILLIS = 120;

    private float progress;
    private long last = Util.getMillis();

    Glide(boolean on) {
        progress = on ? 1 : 0;
    }

    float towards(boolean on) {
        long now = Util.getMillis();
        float step = (now - last) / MILLIS;
        last = now;
        progress = Math.clamp(progress + (on ? step : -step), 0, 1);
        return progress;
    }

    static int mix(float progress, int off, int on) {
        return ARGB.srgbLerp(progress, off, on);
    }

}
