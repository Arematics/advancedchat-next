package com.arematics.advancedchat.core.layout;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import com.arematics.advancedchat.core.config.JsonFile;
import com.google.gson.Gson;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Stores tabs and windows. */
public class LayoutFile {

    private static final String NAME = "layout";

    private final Gson gson = new Gson();
    private final JsonFile file;

    public LayoutFile(@NotNull Path file) {
        this.file = new JsonFile(file);
    }

    /**
     * @return null if there is no file yet
     * @throws IOException if the file cannot be read or is damaged
     */
    public @Nullable Layout read() throws IOException {
        return file.read(NAME, json -> Objects.requireNonNull(gson.fromJson(json, Layout.class)));
    }

    public void write(@NotNull Layout layout) throws IOException {
        file.write(NAME, layout);
    }

}
