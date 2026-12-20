package com.arematics.advancedchat.core.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Function;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A readable JSON file that is never left half written and never lost when it is damaged. */
public class JsonFile {

    private static final int VERSION = 1;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private final Path file;

    public JsonFile(@NotNull Path file) {
        this.file = file;
    }

    /**
     * @param parser may throw anything if the content is wrong
     * @return null if there is no file yet
     * @throws IOException if the file cannot be read; a damaged one is kept as a copy ending in ".broken"
     */
    public <T> @Nullable T read(@NotNull String name, @NotNull Function<JsonElement, T> parser) throws IOException {
        String content;
        try {
            content = Files.readString(file);
        } catch (NoSuchFileException exception) {
            return null;
        }

        try {
            return parser.apply(JsonParser.parseString(content).getAsJsonObject().get(name));
        } catch (RuntimeException exception) {
            throw new IOException("Damaged file, kept as " + keepCopy(), exception);
        }
    }

    /** For a file that could not be read completely, since the next write would remove the rest. */
    public @NotNull Path keepCopy() throws IOException {
        Path copy = file.resolveSibling(file.getFileName() + ".broken");
        return Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Replaces the file in one step. */
    public void write(@NotNull String name, @NotNull Object value) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        root.add(name, gson.toJsonTree(value));

        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, gson.toJson(root));
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

}
