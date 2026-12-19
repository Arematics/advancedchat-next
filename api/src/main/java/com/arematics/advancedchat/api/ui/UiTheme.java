package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.Nullable;

/**
 * Colors of all screens and menus, so everything looks like one piece. All other shades follow from these, and they are
 * adjusted so that text always stays readable.
 *
 * @param accent     for what is chosen or important
 * @param background of screens
 * @param border     around screens, menus and open chat windows; null for a quiet one and none around chat windows
 * @param logo       at the top of screens and tab bars, or null for none
 */
public record UiTheme(int accent, int background, @Nullable Integer border, @Nullable Picture logo) {

    public static final UiTheme DEFAULT = new UiTheme(0xFFAA00, 0x141519, null, null);

    private static final int OPAQUE = 0xFF000000;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LIGHT = 0xFFC8D4FF;
    private static final float MIN_ACCENT = 0.3f;
    private static final float MAX_BACKGROUND = 0.25f;

    public UiTheme {
        accent |= OPAQUE;
        while (brightness(accent) < MIN_ACCENT) accent = mix(accent, WHITE, 0.15f);
        background |= OPAQUE;
        while (brightness(background) > MAX_BACKGROUND) background = mix(background, BLACK, 0.15f);
        if (border != null) border |= OPAQUE;
    }

    public int pointedAccent() {
        return mix(accent, WHITE, 0.25f);
    }

    public int onAccent() {
        return brightness(accent) > 0.5f ? mix(accent, BLACK, 0.9f) : WHITE;
    }

    public int field() {
        return mix(background, BLACK, 0.2f);
    }

    public int card() {
        return mix(background, LIGHT, 0.05f);
    }

    public int control() {
        return mix(background, LIGHT, 0.145f);
    }

    public int controlPointed() {
        return mix(background, LIGHT, 0.225f);
    }

    /** @return the border, or a quiet one if there is none */
    public int outline() {
        return border == null ? mix(background, LIGHT, 0.13f) : border;
    }

    private static int mix(int color, int other, float share) {
        return OPAQUE | mix(color, other, share, 16) | mix(color, other, share, 8) | mix(color, other, share, 0);
    }

    private static int mix(int color, int other, float share, int shift) {
        int from = color >> shift & 0xFF;
        int to = other >> shift & 0xFF;
        return Math.round(from + (to - from) * share) << shift;
    }

    private static float brightness(int color) {
        return (0.3f * (color >> 16 & 0xFF) + 0.59f * (color >> 8 & 0xFF) + 0.11f * (color & 0xFF)) / 255;
    }

}
