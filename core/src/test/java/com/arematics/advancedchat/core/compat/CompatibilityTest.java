package com.arematics.advancedchat.core.compat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.profile.Profile;
import com.arematics.advancedchat.core.profile.ProfileData;
import com.arematics.advancedchat.core.server.ConfigReader;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Servers and files can be older than the mod. Every released version has left examples here, and they always have to
 * mean the same. If one of these tests fails, the change is wrong and not the example, see docs/compatibility.md.
 */
class CompatibilityTest {

    private static final Path EXAMPLES = Path.of("src/test/resources/compat");

    @TempDir
    private Path folder;

    @ParameterizedTest
    @MethodSource("versions")
    void aSetupOfAnOlderServerMeansTheSame(Path version) throws IOException {
        ConfigReader reader = new ConfigReader();
        ServerConfig config = reader.read(read(version.resolve(Examples.SETUP)).getAsJsonObject());

        assertEquals(List.of(), reader.leftOut());
        assertEquals(List.of(), reader.unknownSettings());
        JsonElement understood = read(version.resolve(Examples.UNDERSTOOD));
        assertKept("setup", understood, Examples.GSON.toJsonTree(config));
    }

    @ParameterizedTest
    @MethodSource("versions")
    void olderProfilesKeepEverything(Path version) throws IOException {
        Path stored = version.resolve(Examples.PROFILES);
        ProfileData data = Examples.profileFiles(copy(stored)).read();
        Path written = folder.resolve("written");
        Examples.profileFiles(written).write(data);

        for (Path file : list(stored)) {
            Path again = written.resolve(file.getFileName().toString());
            assertKept(file.getFileName().toString(), read(file), read(again));
        }
    }

    /** Otherwise a newer mod would update the profile with every join and replace own changes. */
    @ParameterizedTest
    @MethodSource("versions")
    void aStoredSetupIsTheOneOfTheServer(Path version) throws IOException {
        ProfileData data = Examples.profileFiles(copy(version.resolve(Examples.PROFILES))).read();
        Profile profile = data.profiles().stream().filter(one -> one.server() != null).findFirst().orElseThrow();
        ServerConfig sent = new ConfigReader().read(read(version.resolve(Examples.SETUP)).getAsJsonObject());

        assertEquals(sent, profile.server().config());
    }

    @ParameterizedTest
    @MethodSource("versions")
    void settingsKeepTheirNamesAndValues(Path version) throws IOException {
        Map<String, Setting<?>> known = new HashMap<>();
        ChatSettings.PAGES.forEach(page -> page.settings().forEach(setting -> known.put(setting.key(), setting)));

        JsonObject settings = read(version.resolve(Examples.SETTINGS)).getAsJsonObject();
        settings.asMap().forEach((key, values) -> {
            assertNotNull(known.get(key), key);
            values.getAsJsonArray().forEach(value ->
                    assertDoesNotThrow(() -> known.get(key).type().parse(value.getAsString()), key));
        });
    }

    /** Without this, a wrong folder would let all other tests succeed. */
    @Test
    void thereAreExamples() throws IOException {
        assertTrue(versions().findAny().isPresent());
    }

    /** What this version writes has to pass as well, before it is released. */
    @Test
    void theNextExamplesWork() throws IOException {
        Path next = folder.resolve("next");
        Examples.write(next);
        aSetupOfAnOlderServerMeansTheSame(next);
        olderProfilesKeepEverything(next);
        aStoredSetupIsTheOneOfTheServer(next);
        settingsKeepTheirNamesAndValues(next);
    }

    /** Not a test: scripts/compat-examples.sh writes the examples of a new version with it. */
    @Test
    @EnabledIfSystemProperty(named = "compat.version", matches = ".+")
    void writeExamples() throws IOException {
        Examples.write(EXAMPLES.resolve(System.getProperty("compat.version")));
    }

    private static Stream<Path> versions() throws IOException {
        return list(EXAMPLES).stream();
    }

    private static List<Path> list(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> !file.getFileName().toString().startsWith(".")).sorted().toList();
        }
    }

    /** Reading may repair files, the examples have to stay as they are. */
    private Path copy(Path stored) throws IOException {
        Path copy = Files.createTempDirectory(folder, "stored");
        for (Path file : list(stored)) Files.copy(file, copy.resolve(file.getFileName().toString()));
        return copy;
    }

    private static JsonElement read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file));
    }

    /** New values are fine, but every old one has to be there unchanged. */
    private static void assertKept(String place, JsonElement before, JsonElement after) {
        assertNotNull(after, place + " is gone");
        if (before instanceof JsonObject object) {
            assertTrue(after.isJsonObject(), place);
            object.asMap().forEach((key, value) ->
                    assertKept(place + "." + key, value, after.getAsJsonObject().get(key)));
            return;
        }
        if (before instanceof JsonArray array) {
            assertTrue(after.isJsonArray(), place);
            assertEquals(array.size(), after.getAsJsonArray().size(), place);
            for (int index = 0; index < array.size(); index++) {
                assertKept(place + "[" + index + "]", array.get(index), after.getAsJsonArray().get(index));
            }
            return;
        }
        assertEquals(before, after, place);
    }

}
