package com.arematics.advancedchat.core.profile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import com.arematics.advancedchat.core.config.JsonFile;
import com.arematics.advancedchat.core.config.SettingsFile;
import com.arematics.advancedchat.core.filter.FilterFile;
import com.arematics.advancedchat.core.layout.LayoutFile;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The profile everybody has is spread over three small files, so most players find their settings where they expect
 * them. All others are in one file.
 */
public class ProfileFiles {

    private static final String NAME = "profiles";

    private final Gson gson = new Gson();
    private final SettingsFile settings;
    private final LayoutFile layout;
    private final FilterFile filters;
    private final JsonFile others;
    private final BiConsumer<String, IOException> problems;
    private @Nullable ProfileData written;

    /** @param problems gets the name of the file. What cannot be read starts empty. */
    public ProfileFiles(@NotNull Path folder, @NotNull BiConsumer<String, IOException> problems) {
        this.settings = new SettingsFile(folder.resolve("settings.json"));
        this.layout = new LayoutFile(folder.resolve("layout.json"));
        this.filters = new FilterFile(folder.resolve("filters.json"));
        this.others = new JsonFile(folder.resolve("profiles.json"));
        this.problems = problems;
    }

    public @NotNull ProfileData read() {
        Profile standard = Profile.standard(
                read("settings", settings::read, Map.of()),
                read("layout", layout::read, null),
                read("filters", filters::read, List.of())
        );
        Others stored = read(NAME, this::readOthers, null);

        List<Profile> profiles = new ArrayList<>(List.of(standard));
        if (stored != null) profiles.addAll(stored.profiles);
        written = stored == null
                ? new ProfileData(profiles, Map.of(), Set.of())
                : new ProfileData(profiles, stored.servers, stored.favorites);
        return written;
    }

    /** A profile that cannot be read, for example from a newer version, does not take the others with it. */
    private @Nullable Others readOthers() throws IOException {
        List<RuntimeException> broken = new ArrayList<>();
        Others stored = others.read(NAME, json -> {
            JsonObject content = json.getAsJsonObject();
            List<Profile> readable = new ArrayList<>();
            for (JsonElement profile : content.remove("profiles").getAsJsonArray()) {
                try {
                    readable.add(Objects.requireNonNull(gson.fromJson(profile, Profile.class)));
                } catch (RuntimeException exception) {
                    broken.add(exception);
                }
            }
            Others rest = gson.fromJson(content, Others.class);
            return new Others(readable, rest.servers, rest.favorites);
        });
        if (!broken.isEmpty()) {
            String lost = broken.size() + " damaged profiles, the whole file is kept as " + others.keepCopy();
            problems.accept(NAME, new IOException(lost, broken.getFirst()));
        }
        return stored;
    }

    /** Only touches files whose content is different. */
    public void write(@NotNull ProfileData data) {
        Profile standard = data.profiles().getFirst();
        Profile before = written == null ? null : written.profiles().getFirst();
        if (before == null || !before.settings().equals(standard.settings())) {
            write("settings", () -> settings.write(standard.settings()));
        }
        if (before == null || !before.layout().equals(standard.layout())) {
            write("layout", () -> layout.write(standard.layout()));
        }
        if (before == null || !before.filters().equals(standard.filters())) {
            write("filters", () -> filters.write(standard.filters()));
        }

        Others changed = Others.of(data);
        if (written == null || !Others.of(written).equals(changed)) write(NAME, () -> others.write(NAME, changed));
        written = data;
    }

    private <T> T read(String name, Reader<T> reader, T otherwise) {
        try {
            T read = reader.read();
            return read == null ? otherwise : read;
        } catch (IOException exception) {
            problems.accept(name, exception);
            return otherwise;
        }
    }

    private void write(String name, Writer writer) {
        try {
            writer.write();
        } catch (IOException exception) {
            problems.accept(name, exception);
        }
    }

    private record Others(List<Profile> profiles, Map<String, ServerMemory> servers, Set<String> favorites) {

        private Others {
            profiles = profiles == null ? List.of() : List.copyOf(profiles);
            servers = Map.copyOf(servers);
            // Files of older versions have none
            favorites = favorites == null ? Set.of() : Set.copyOf(favorites);
        }

        private static Others of(ProfileData data) {
            return new Others(data.profiles().subList(1, data.profiles().size()), data.servers(), data.favorites());
        }

    }

    private interface Reader<T> {

        T read() throws IOException;

    }

    private interface Writer {

        void write() throws IOException;

    }

}
