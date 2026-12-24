package com.arematics.advancedchat.ui;

import org.jetbrains.annotations.NotNull;

/** Arithmetic with ARGB colors. */
public final class Colors {

    private static final int OPAQUE = 0xFF000000;

    private Colors() {
    }

    public static int mix(float share, int from, int to) {
        return channel(share, from, to, 24) | channel(share, from, to, 16)
                | channel(share, from, to, 8) | channel(share, from, to, 0);
    }

    private static int channel(float share, int from, int to, int shift) {
        int start = from >>> shift & 0xFF;
        int end = to >>> shift & 0xFF;
        return start + (int) Math.floor(share * (end - start)) << shift;
    }

    /** @param hue from 0 to 1, like the others */
    public static int fromHsv(float hue, float saturation, float value) {
        int sector = (int) (hue * 6) % 6;
        float position = hue * 6 - (int) (hue * 6);
        float low = value * (1 - saturation);
        float falling = value * (1 - position * saturation);
        float rising = value * (1 - (1 - position) * saturation);
        return switch (sector) {
            case 0 -> of(value, rising, low);
            case 1 -> of(falling, value, low);
            case 2 -> of(low, value, rising);
            case 3 -> of(low, falling, value);
            case 4 -> of(rising, low, value);
            default -> of(value, low, falling);
        };
    }

    private static int of(float red, float green, float blue) {
        return OPAQUE | (int) (red * 255) << 16 | (int) (green * 255) << 8 | (int) (blue * 255);
    }

    /** @return hue, saturation and value from 0 to 1 */
    public static float @NotNull [] toHsv(int rgb) {
        int red = rgb >> 16 & 0xFF;
        int green = rgb >> 8 & 0xFF;
        int blue = rgb & 0xFF;
        int highest = Math.max(red, Math.max(green, blue));
        float range = highest - Math.min(red, Math.min(green, blue));
        if (range == 0) return new float[]{0, 0, highest / 255f};

        float hue = highest == red ? (green - blue) / range
                                   : highest == green ? 2 + (blue - red) / range : 4 + (red - green) / range;
        return new float[]{(hue < 0 ? hue + 6 : hue) / 6, range / highest, highest / 255f};
    }

}
