package com.arematics.advancedchat.api.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PictureScalerTest {

    private static final int ORANGE = 0xFFFF8800;

    @Test
    void oneColorStaysTheSame() {
        int[] picture = new int[20 * 10];
        Arrays.fill(picture, ORANGE);

        int[] expected = new int[7 * 3];
        Arrays.fill(expected, ORANGE);
        assertArrayEquals(expected, PictureScaler.scale(picture, 20, 10, 7, 3));
    }

    @Test
    void sameSizeKeepsEveryPixel() {
        int[] picture = {0xFF000000, 0xFFFFFFFF, 0, ORANGE, 0xFF123456, 0xFF654321};

        assertArrayEquals(picture, PictureScaler.scale(picture, 3, 2, 3, 2));
    }

    @Test
    void thinLinesSurvive() {
        int[] picture = new int[40];
        Arrays.fill(picture, 0xFF000000);
        picture[13] = 0xFFFFFFFF;

        int[] scaled = PictureScaler.scale(picture, 40, 1, 10, 1);
        assertTrue((scaled[3] & 0xFF) > 40);
    }

    @Test
    void invisiblePixelsDoNotDarkenTheEdge() {
        int[] picture = {ORANGE, ORANGE, ORANGE, 0, 0, 0, 0, 0};

        int[] scaled = PictureScaler.scale(picture, 8, 1, 4, 1);
        int alpha = scaled[1] >>> 24;
        assertTrue(alpha > 60 && alpha < 200);
        assertEquals(ORANGE & 0xFFFFFF, scaled[1] & 0xFFFFFF);
    }

}
