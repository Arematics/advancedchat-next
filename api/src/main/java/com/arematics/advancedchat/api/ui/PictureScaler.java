package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.NotNull;

/**
 * Makes pictures smaller without losing thin lines, which happens if the game draws them directly: it only skips pixels.
 * Uses a Lanczos filter, since an average looks blurry.
 */
public final class PictureScaler {

    private static final int REACH = 3;
    private static final int CHANNELS = 4;

    private PictureScaler() {
    }

    /**
     * @param argb rows from top to bottom
     * @return the same picture in the new size
     */
    public static int @NotNull [] scale(int @NotNull [] argb, int width, int height, int newWidth, int newHeight) {
        float[][] rows = new float[height][];
        for (int y = 0; y < height; y++) rows[y] = row(argb, y * width, width);

        // The same step twice, turned around in between
        float[][] turned = turn(shrink(turn(rows, width), newWidth), height);
        float[][] scaled = shrink(turned, newHeight);
        int[] result = new int[newWidth * newHeight];
        for (int y = 0; y < newHeight; y++) {
            for (int x = 0; x < newWidth; x++) result[y * newWidth + x] = argb(scaled[y], x * CHANNELS);
        }
        return result;
    }

    /** Mixes whole rows, every new one out of those around its place. */
    private static float[][] shrink(float[][] rows, int size) {
        double step = (double) rows.length / size;
        double stretch = Math.max(1, step);
        float[][] result = new float[size][rows[0].length];
        for (int index = 0; index < size; index++) {
            double center = (index + 0.5) * step - 0.5;
            int start = Math.max(0, (int) Math.ceil(center - REACH * stretch));
            int end = Math.min(rows.length - 1, (int) Math.floor(center + REACH * stretch));
            double total = 0;
            for (int row = start; row <= end; row++) total += weight((row - center) / stretch);
            for (int row = start; row <= end; row++) {
                float share = (float) (weight((row - center) / stretch) / total);
                for (int value = 0; value < rows[row].length; value++) result[index][value] += share * rows[row][value];
            }
        }
        return result;
    }

    private static double weight(double distance) {
        if (distance == 0) return 1;
        if (Math.abs(distance) >= REACH) return 0;

        double angle = Math.PI * distance;
        return REACH * Math.sin(angle) * Math.sin(angle / REACH) / (angle * angle);
    }

    private static float[][] turn(float[][] rows, int width) {
        float[][] columns = new float[width][rows.length * CHANNELS];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < width; x++) System.arraycopy(rows[y], x * CHANNELS, columns[x], y * CHANNELS, CHANNELS);
        }
        return columns;
    }

    /** Colors are multiplied with the opacity, otherwise invisible pixels would darken the edges. */
    private static float[] row(int[] argb, int start, int width) {
        float[] row = new float[width * CHANNELS];
        for (int x = 0; x < width; x++) {
            int color = argb[start + x];
            float alpha = (color >>> 24) / 255f;
            row[x * CHANNELS] = alpha;
            for (int channel = 1; channel < CHANNELS; channel++) {
                row[x * CHANNELS + channel] = alpha * (color >> 24 - 8 * channel & 0xFF);
            }
        }
        return row;
    }

    private static int argb(float[] row, int start) {
        float alpha = Math.clamp(row[start], 0, 1);
        int color = Math.round(255 * alpha);
        if (color == 0) return 0;

        for (int channel = 1; channel < CHANNELS; channel++) {
            color = color << 8 | Math.clamp(Math.round(row[start + channel] / alpha), 0, 255);
        }
        return color;
    }

}
