package com.arematics.advancedchat.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import com.arematics.advancedchat.core.server.ConfigReader;
import com.arematics.advancedchat.server.ServerSetup.Rule;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The files of the plugin. Reads them once; a file with a mistake is reported and left out. */
public class SetupFiles {

    private static final String MAIN = "config.yml";
    private static final String ENDING = ".yml";
    private static final List<String> EXAMPLES = List.of(MAIN, "configs/team.yml", "configs/player.yml");
    private static final List<String> CONTENT = List.of(
            "name", "description", "settings", "tabs", "windows", "filters", "examples"
    );

    private final Path folder;
    private final Consumer<String> problems;
    private boolean failed;

    public SetupFiles(@NotNull Path folder, @NotNull Consumer<String> problems) {
        this.folder = folder;
        this.problems = problems;
    }

    /** Examples only come with the first start, so deleted ones stay away. */
    public void createExamples() throws IOException {
        if (Files.exists(folder.resolve(MAIN))) return;

        for (String example : EXAMPLES) {
            Path file = folder.resolve(example);
            if (Files.exists(file)) continue;

            Files.createDirectories(file.getParent());
            try (InputStream content = SetupFiles.class.getResourceAsStream("/advancedchat-examples/" + example)) {
                Files.copy(Objects.requireNonNull(content), file);
            }
        }
    }

    /** @return null if something is missing, then players could get a configuration that is meant for others */
    public @Nullable ServerSetup readComplete() {
        try {
            ServerSetup setup = read();
            return failed ? null : setup;
        } catch (IOException exception) {
            problems.accept("Could not read the files: " + exception);
            return null;
        }
    }

    /** @throws IOException if the folder cannot be read */
    @NotNull ServerSetup read() throws IOException {
        JsonObject main = new JsonObject();
        try {
            main = YamlJson.read(Files.readString(folder.resolve(MAIN)));
        } catch (IllegalArgumentException exception) {
            fail("config.yml: " + exception.getMessage());
        }
        JsonObject theme = main.has("theme") && main.get("theme").isJsonObject()
                ? main.getAsJsonObject("theme")
                : new JsonObject();
        Map<String, JsonObject> configs = readConfigs(theme);
        return new ServerSetup(rules(main, configs), Map.copyOf(configs));
    }

    /** @return true if something is missing, then players could get a configuration that is meant for others */
    boolean hasFailed() {
        return failed;
    }

    private Map<String, JsonObject> readConfigs(JsonObject theme) throws IOException {
        Map<String, JsonObject> configs = new HashMap<>();
        Path directory = folder.resolve("configs");
        if (!Files.isDirectory(directory)) return configs;

        List<Path> files;
        try (Stream<Path> found = Files.list(directory)) {
            files = found.filter(file -> file.toString().endsWith(ENDING)).sorted().toList();
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            try {
                String id = name.substring(0, name.length() - ENDING.length());
                configs.put(id, config(id, YamlJson.read(Files.readString(file)), theme));
            } catch (RuntimeException exception) {
                fail("configs/" + name + ": " + exception.getMessage());
            }
        }
        return configs;
    }

    private JsonObject config(String id, JsonObject file, JsonObject theme) {
        JsonObject config = new JsonObject();
        config.addProperty("type", "config");
        config.addProperty("id", id);
        CONTENT.stream().filter(file::has).forEach(key -> config.add(key, file.get(key)));
        config.add("theme", theme(theme, file));
        config.addProperty("revision", hash(config.toString()));

        ConfigReader reader = new ConfigReader();
        reader.read(config);
        // Newer mods skip what they do not know, but here it is a mistake somebody can fix
        if (!reader.leftOut().isEmpty()) throw new IllegalArgumentException(reader.leftOut().getFirst());
        reader.unknownSettings().forEach(key ->
                problems.accept("configs/" + id + ENDING + ": unknown setting or wrong value: " + key));
        return config;
    }

    /** @return the theme of the server with everything the file does differently, ready to send */
    private JsonObject theme(JsonObject server, JsonObject file) {
        JsonObject theme = server.deepCopy();
        JsonObject own = file.has("theme") ? file.getAsJsonObject("theme") : new JsonObject();
        own.entrySet().forEach(entry -> theme.add(entry.getKey(), entry.getValue()));

        String logo = text(theme, "logo");
        if (logo.isEmpty()) return theme;
        try {
            byte[] png = Files.readAllBytes(folder.resolve(logo));
            theme.addProperty("logo", Base64.getEncoder().encodeToString(png));
            return theme;
        } catch (IOException exception) {
            throw new IllegalArgumentException("logo: cannot read " + logo, exception);
        }
    }

    private List<Rule> rules(JsonObject main, Map<String, JsonObject> configs) {
        List<Rule> rules = new ArrayList<>();
        if (!main.has("configs")) return rules;

        try {
            JsonArray given = main.getAsJsonArray("configs");
            for (JsonElement element : given) {
                JsonObject rule = element.getAsJsonObject();
                String id = text(rule, "id");
                if (!configs.containsKey(id)) fail("config.yml: there is no valid configs/" + id + ENDING);
                rules.add(new Rule(id, text(rule, "permission")));
            }
        } catch (RuntimeException exception) {
            fail("config.yml: configs: " + exception.getMessage());
            return List.of();
        }
        return List.copyOf(rules);
    }

    private void fail(String problem) {
        failed = true;
        problems.accept(problem);
    }

    private static String text(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsString() : "";
    }

    /** The same content always has the same revision, also after a restart or on another server of a network. */
    private static String hash(String content) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

}
