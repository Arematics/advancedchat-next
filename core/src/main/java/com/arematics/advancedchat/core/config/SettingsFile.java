package com.arematics.advancedchat.core.config;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.JsonElement;
import org.jetbrains.annotations.NotNull;

/** Stores the choices of the player. */
public class SettingsFile {

    private static final String NAME = "settings";

    private final JsonFile file;

    public SettingsFile(@NotNull Path file) {
        this.file = new JsonFile(file);
    }

    /**
     * @return no values if there is no file yet
     * @throws IOException if the file cannot be read or is damaged
     */
    public @NotNull Map<String, String> read() throws IOException {
        Map<String, String> values = file.read(NAME, this::parse);
        return values == null ? Map.of() : values;
    }

    public void write(@NotNull Map<String, String> values) throws IOException {
        file.write(NAME, values);
    }

    private Map<String, String> parse(JsonElement settings) {
        Map<String, String> values = new HashMap<>();
        settings.getAsJsonObject().entrySet()
                .forEach(entry -> values.put(entry.getKey(), entry.getValue().getAsString()));
        return values;
    }

}
