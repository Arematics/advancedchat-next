package com.arematics.advancedchat.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ColorsTest {

    @Test
    void mixes() {
        assertEquals(0x80102030, Colors.mix(0, 0x80102030, 0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, Colors.mix(1, 0x00000000, 0xFFFFFFFF));
        assertEquals(0x7F7F007F, Colors.mix(0.5f, 0x00FF00FF, 0xFF000000));
    }

    @ParameterizedTest
    @ValueSource(ints = {0x000000, 0xFFFFFF, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFAA00, 0x12AB9F, 0x808080})
    void surviveTheWayToHsvAndBack(int color) {
        float[] parts = Colors.toHsv(color);
        int back = Colors.fromHsv(parts[0], parts[1], parts[2]);
        for (int shift = 0; shift <= 16; shift += 8) {
            assertEquals(color >> shift & 0xFF, back >> shift & 0xFF, 1);
        }
    }

    @Test
    void hueEndsWhereItStarts() {
        assertEquals(0xFFFF0000, Colors.fromHsv(0, 1, 1));
        assertEquals(0xFFFF0000, Colors.fromHsv(1, 1, 1));
    }

}
