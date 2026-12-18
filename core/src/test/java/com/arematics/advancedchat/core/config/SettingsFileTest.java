package com.arematics.advancedchat.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsFileTest {

    @TempDir
    private Path folder;

    @Test
    void readsWhatItWrote() throws IOException {
        SettingsFile file = new SettingsFile(folder.resolve("new/settings.json"));
        assertEquals(Map.of(), file.read());

        Map<String, String> values = Map.of("time.format", "[HH:mm]", "a", "äöü <b>");
        file.write(values);

        assertEquals(values, file.read());
    }

    @Test
    void keepsACopyOfDamagedFiles() throws IOException {
        Path path = folder.resolve("settings.json");
        for (String damaged : List.of("{\"settings\": {", "", "[]", "{}", "{\"settings\": 1}", "{\"settings\": {\"a\": {}}}")) {
            Files.writeString(path, damaged);

            assertThrows(IOException.class, () -> new SettingsFile(path).read(), damaged);
            assertEquals(damaged, Files.readString(folder.resolve("settings.json.broken")));
        }
    }

}
