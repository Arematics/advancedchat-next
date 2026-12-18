package com.arematics.advancedchat.core.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;

/** Stores the choices of the player as readable JSON. */
public class SettingsFile {

    private static final int VERSION = 1;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private final Path file;

    public SettingsFile(@NotNull Path file) {
        this.file = file;
    }

    /**
     * @return no values if there is no file yet
     * @throws IOException if the file cannot be read; a damaged one is kept as a copy ending in ".broken"
     */
    public @NotNull Map<String, String> read() throws IOException {
        String content;
        try {
            content = Files.readString(file);
        } catch (NoSuchFileException exception) {
            return Map.of();
        }

        try {
            Map<String, String> values = new HashMap<>();
            JsonObject settings = JsonParser.parseString(content).getAsJsonObject().getAsJsonObject("settings");
            settings.entrySet().forEach(entry -> values.put(entry.getKey(), entry.getValue().getAsString()));
            return values;
        } catch (JsonParseException | IllegalStateException | NullPointerException | ClassCastException
                 | UnsupportedOperationException exception) {
            Path copy = file.resolveSibling(file.getFileName() + ".broken");
            Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
            throw new IOException("Damaged settings, kept as " + copy, exception);
        }
    }

    /** Replaces the file in one step, so a crash never leaves half of it. */
    public void write(@NotNull Map<String, String> values) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        root.add("settings", gson.toJsonTree(values));

        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, gson.toJson(root));
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

}
