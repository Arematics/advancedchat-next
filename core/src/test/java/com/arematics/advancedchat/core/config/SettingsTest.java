package com.arematics.advancedchat.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.config.SettingType;
import org.junit.jupiter.api.Test;

class SettingsTest {

    private static final Setting<Integer> SIZE = new Setting<>("size", new SettingType.Number(0, 10, 1), 5);
    private static final Setting<Integer> COLOR = new Setting<>("color", new SettingType.Color(), 0xFF0000);

    private final Settings settings = new Settings();

    @Test
    void strongerLayersWin() {
        assertEquals(5, settings.get(SIZE));

        settings.set(Layer.USER, SIZE, "6");
        assertEquals(6, settings.get(SIZE));

        settings.set(Layer.SERVER, SIZE, "7");
        assertEquals(7, settings.get(SIZE));
        assertEquals(Layer.SERVER, settings.origin(SIZE));

        settings.set(Layer.USER_ON_SERVER, SIZE, "8");
        assertEquals(8, settings.get(SIZE));
    }

    @Test
    void choicesOnAServerDoNotChangeTheOwnSettings() {
        settings.choose(SIZE, "6");
        settings.load(Layer.SERVER, Map.of("size", "7"));
        assertFalse(settings.isChosen(SIZE));

        settings.choose(SIZE, "8");
        settings.choose(COLOR, "#00FF00");
        assertEquals(8, settings.get(SIZE));
        assertEquals(Map.of("size", "6", "color", "#00FF00"), settings.values(Layer.USER));

        settings.forget(SIZE);
        assertEquals(7, settings.get(SIZE));
        settings.load(Layer.SERVER, Map.of());
        assertEquals(6, settings.get(SIZE));
    }

    @Test
    void refusesInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> settings.set(Layer.USER, SIZE, "11"));
        assertThrows(IllegalArgumentException.class, () -> settings.set(Layer.USER, COLOR, "red"));
        assertEquals(Layer.DEFAULT, settings.origin(SIZE));
    }

    @Test
    void invalidStoredValuesFallBackAndUnknownKeysSurvive() {
        Map<String, String> stored = Map.of("size", "many", "other.extension", "value");

        settings.load(Layer.USER, stored);

        assertEquals(5, settings.get(SIZE));
        assertEquals(Layer.DEFAULT, settings.origin(SIZE));
        assertEquals(stored, settings.values(Layer.USER));
    }

    @Test
    void undoTreatsOneDragAsOneStep() {
        settings.set(Layer.USER, COLOR, "#00FF00");
        settings.set(Layer.USER, SIZE, "6");
        settings.set(Layer.USER, SIZE, "7");

        assertEquals("size", settings.undo());
        assertEquals(5, settings.get(SIZE));
        assertEquals(0x00FF00, settings.get(COLOR));

        assertEquals("color", settings.undo());
        assertFalse(settings.canUndo());
        assertNull(settings.undo());
    }

    @Test
    void colorsAreWrittenReadably() {
        settings.set(Layer.USER, COLOR, "#00aa00");

        assertEquals("#00AA00", settings.getText(COLOR));
    }

}
