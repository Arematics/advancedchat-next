package com.arematics.advancedchat.core.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FilterFileTest {

    @TempDir
    private Path folder;
    private Path path;
    private FilterFile file;

    @BeforeEach
    void setUp() {
        path = folder.resolve("filters.json");
        file = new FilterFile(path);
    }

    @Test
    void everythingIsStored() throws IOException {
        assertEquals(List.of(), file.read());

        List<ChatFilter> filters = List.of(full(), ChatFilter.create("two", ""));
        file.write(filters);

        assertEquals(filters, file.read());
    }

    @Test
    void missingValuesBecomeDefaultsAndDoubleIdsAreRepaired() throws IOException {
        String filter = "{\"id\": \"a\", \"enabled\": true, \"condition\": {\"text\": \"hi\"}}";
        Files.writeString(path, "{\"filters\": [" + filter + ", " + filter + "]}");

        List<ChatFilter> filters = file.read();

        assertEquals(FilterMatch.CONTAINS, filters.getFirst().condition().match());
        assertEquals(FilterAction.NOTHING, filters.getFirst().action());
        assertNotEquals(filters.getFirst().id(), filters.getLast().id());
    }

    @Test
    void damagedFileIsKept() throws IOException {
        for (String damaged : List.of("{", "{\"filters\": [null]}", "{\"filters\": [{}]}", "{}")) {
            Files.writeString(path, damaged);

            assertThrows(IOException.class, file::read, damaged);
            assertEquals(damaged, Files.readString(folder.resolve("filters.json.broken")));
        }
    }

    @Test
    void sharedFilterIsANewOne() {
        ChatFilter original = full();

        ChatFilter pasted = FilterFile.parseShared(FilterFile.share(original));

        assertEquals(original.condition(), pasted.condition());
        assertEquals(original.action(), pasted.action());
        assertNotEquals(original.id(), pasted.id());
        assertNotEquals(original.children().getFirst().id(), pasted.children().getFirst().id());
    }

    @Test
    void anythingElseIsRefused() {
        List<String> texts = List.of(
                "", "hello", "[]", "{}", "null", "5", "{\"id\": 1}", "{\"children\":[".repeat(3000), "x".repeat(60_000)
        );
        for (String text : texts) {
            assertThrows(IllegalArgumentException.class, () -> FilterFile.parseShared(text));
        }
        assertTrue(FilterFile.share(full()).startsWith("{"));
    }

    private ChatFilter full() {
        return new ChatFilter(
                "full", "Name", false,
                new FilterCondition(FilterMatch.REGEX, "^a\\\\b", true, FilterSource.PLAYERS, "Alex", "example.com"),
                new FilterAction(Replacement.FOUND_TEXT, "&c$0", 0xFF0000, true, 0x112233, Notice.TOAST, "a.b", true),
                List.of(ChatFilter.create("child", ""))
        );
    }

}
