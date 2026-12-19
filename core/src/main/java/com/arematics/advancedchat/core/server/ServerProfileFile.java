package com.arematics.advancedchat.core.server;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import com.arematics.advancedchat.core.config.JsonFile;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.jetbrains.annotations.NotNull;

/** Stores the decisions of the player, sorted by the address of the server. */
public class ServerProfileFile {

    private static final String NAME = "servers";

    private final JsonFile file;

    public ServerProfileFile(@NotNull Path file) {
        this.file = new JsonFile(file);
    }

    /** @throws IOException if the file cannot be read or is damaged */
    public @NotNull Map<String, KnownServer> read() throws IOException {
        Map<String, KnownServer> servers = file.read(NAME, json ->
                new Gson().fromJson(json, new TypeToken<Map<String, KnownServer>>() { }));
        return servers == null ? Map.of() : servers;
    }

    public void write(@NotNull Map<String, KnownServer> servers) throws IOException {
        file.write(NAME, servers);
    }

}
