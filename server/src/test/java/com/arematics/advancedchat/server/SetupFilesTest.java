package com.arematics.advancedchat.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SetupFilesTest {

    @TempDir
    private Path folder;
    private final List<String> problems = new ArrayList<>();
    private SetupFiles files;

    @BeforeEach
    void copyExamples() throws IOException {
        new SetupFiles(folder, problems::add).createExamples();
    }

    @Test
    void deletedExamplesStayAway() throws IOException {
        Files.delete(folder.resolve("configs/team.yml"));
        new SetupFiles(folder, problems::add).createExamples();
        assertFalse(Files.exists(folder.resolve("configs/team.yml")));
        assertNull(files().readComplete());
    }

    @Test
    void filesOnlyContainPlainValues() throws IOException {
        for (String content : List.of("- list", "a: [", "theme: !!java.net.URL [\"http://localhost\"]")) {
            Files.writeString(folder.resolve("config.yml"), content);
            problems.clear();
            assertNull(files().readComplete(), content);
            assertEquals(1, problems.size(), content);
        }
        Files.writeString(folder.resolve("config.yml"), "");
        assertEquals(List.of(), read().rules());
    }

    @Test
    void examplesAreValid() throws IOException {
        ServerSetup setup = read();

        assertEquals(List.of(), problems);
        assertEquals(Set.of("team", "player"), setup.configs().keySet());
        assertTrue(setup.configs().get("team").getAsJsonObject("settings").has("time.enabled"));
        assertEquals("#FFAA00", accent(setup, "player"));
        assertEquals("#FF5555", accent(setup, "team"));
    }

    @Test
    void thePermissionDecides() throws IOException {
        ServerSetup setup = read();

        assertEquals("team", setup.choose("advancedchat.config.team"::equals));
        assertEquals("player", setup.choose(permission -> false));
        assertNull(ServerSetup.EMPTY.choose(permission -> true));
    }

    @Test
    void revisionFollowsTheContent() throws IOException {
        String before = revision("player");
        assertEquals(before, revision("player"));

        replace("configs/player.yml", "Players", "Everybody");
        String changed = revision("player");
        assertNotEquals(before, changed);

        replace("config.yml", "#FFAA00", "#00AAFF");
        assertNotEquals(changed, revision("player"));
    }

    @Test
    void everyMistakeIsReported() throws IOException {
        replace("configs/team.yml", "match: contains", "match: nothing");
        replace("configs/player.yml", "time.enabled", "time.unknown");
        ServerSetup setup = read();

        assertTrue(files.hasFailed());
        assertEquals(Set.of("player"), setup.configs().keySet());
        // The file, the rule pointing to it and the setting
        assertEquals(3, problems.size(), problems.toString());
        assertTrue(problems.stream().anyMatch(problem -> problem.contains("nothing") && problem.contains("contains")));
        assertEquals("player", setup.choose(permission -> true));
    }

    @Test
    void unknownSettingsDoNotStopTheRest() throws IOException {
        replace("configs/player.yml", "time.enabled", "time.unknown");

        assertEquals(Set.of("team", "player"), read().configs().keySet());
        assertFalse(files.hasFailed());
        assertEquals(1, problems.size());
    }

    @Test
    void brokenLogoIsReported() throws IOException {
        Files.writeString(folder.resolve("logo.png"), "no picture");
        replace("config.yml", "logo: \"\"", "logo: \"logo.png\"");
        assertTrue(read().configs().isEmpty());

        replace("config.yml", "logo.png", "missing.png");
        assertTrue(read().configs().isEmpty());
        assertTrue(problems.getFirst().contains("missing.png"));
    }

    private String accent(ServerSetup setup, String id) {
        return setup.configs().get(id).getAsJsonObject("theme").get("accent").getAsString();
    }

    private String revision(String id) throws IOException {
        return read().configs().get(id).get("revision").getAsString();
    }

    private void replace(String file, String before, String after) throws IOException {
        Path path = folder.resolve(file);
        Files.writeString(path, Files.readString(path).replace(before, after));
    }

    private ServerSetup read() throws IOException {
        problems.clear();
        return files().read();
    }

    private SetupFiles files() {
        files = new SetupFiles(folder, problems::add);
        return files;
    }

}
