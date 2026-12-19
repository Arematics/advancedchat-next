package com.arematics.advancedchat.core.input;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import com.arematics.advancedchat.core.config.JsonFile;
import com.google.gson.Gson;
import org.jetbrains.annotations.NotNull;

public class ShortcodeFile {

    private static final String NAME = "shortcodes";

    private final JsonFile file;

    public ShortcodeFile(@NotNull Path file) {
        this.file = new JsonFile(file);
    }

    /**
     * @return the defaults if there is no file yet
     * @throws IOException if the file cannot be read or is damaged
     */
    public @NotNull List<Shortcode> read() throws IOException {
        Shortcode[] stored = file.read(NAME, json -> {
            Shortcode[] codes = new Gson().fromJson(json, Shortcode[].class);
            Stream.of(codes).forEach(Objects::requireNonNull);
            return codes;
        });
        if (stored == null) return Shortcode.DEFAULTS;

        Set<String> names = new HashSet<>();
        return Stream.of(stored).filter(code -> names.add(code.name())).toList();
    }

    public void write(@NotNull List<Shortcode> codes) throws IOException {
        file.write(NAME, codes);
    }

}
