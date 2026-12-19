package com.arematics.advancedchat.api.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;

class UiThemeTest {

    @Test
    void readableColorsStayAsTheyAre() {
        UiTheme theme = new UiTheme(0x28A0FF, 0x101830, 0xFF0000, null);

        assertEquals(0xFF28A0FF, theme.accent());
        assertEquals(0xFF101830, theme.background());
        assertEquals(0xFFFF0000, theme.outline());
    }

    @Test
    void unreadableColorsAreAdjusted() {
        UiTheme theme = new UiTheme(0x000000, 0xFFFFFF, null, null);

        assertNotEquals(0xFF000000, theme.accent());
        assertNotEquals(0xFFFFFFFF, theme.background());
        // White text needs a dark background, dark text a bright button
        assertEquals(0xFFFFFFFF, theme.onAccent());
        assertNotEquals(0xFFFFFFFF, UiTheme.DEFAULT.onAccent());
    }

    @Test
    void onlySmallPicturesAreAccepted() {
        assertThrows(IllegalArgumentException.class, () -> new Picture(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> new Picture(new byte[100]));
        assertThrows(IllegalArgumentException.class, () -> new Picture(png(5000, 10)));
        assertThrows(IllegalArgumentException.class, () -> new Picture(png(-1, 10)));

        Picture wide = new Picture(png(200, 50));
        assertEquals(40, wide.widthFor(10, 90));
        assertEquals(30, wide.widthFor(10, 30));
        assertEquals(wide, new Picture(png(200, 50)));
    }

    private static byte[] png(int width, int height) {
        return ByteBuffer.allocate(40)
                .putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(width).putInt(height)
                .array();
    }

}
