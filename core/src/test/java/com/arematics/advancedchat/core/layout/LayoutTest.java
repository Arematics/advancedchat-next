package com.arematics.advancedchat.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LayoutTest {

    private static final Placement PLACE = new Placement(0.5, 0.25, 200, 90);

    private final Layout layout = Layout.of(tab("a")).add(tab("b"), 0).add(tab("c"), 0);

    @Test
    void newTabsAreShown() {
        assertEquals(List.of("a", "b", "c"), layout.windows().getFirst().tabs());
        assertEquals("c", layout.windows().getFirst().active());
    }

    @Test
    void detachedTabsGetTheirOwnWindow() {
        Layout changed = layout.detach("c", PLACE);

        assertEquals(List.of("a", "b"), changed.windows().getFirst().tabs());
        assertEquals("a", changed.windows().getFirst().active());
        assertEquals(WindowState.of("c", PLACE), changed.windows().getLast());
    }

    @Test
    void emptyWindowsDisappear() {
        Layout changed = layout.detach("c", PLACE).move("c", 0, 0);

        assertEquals(1, changed.windows().size());
        assertEquals(List.of("c", "a", "b"), changed.windows().getFirst().tabs());
        assertEquals(1, Layout.of(tab("a")).detach("a", PLACE).windows().size());
    }

    @Test
    void windowsWithOneTabKeepTheirOptionsWhenMoved() {
        WindowState locked = new WindowState(List.of("c"), "c", PLACE, true);
        Layout changed = layout.detach("c", PLACE).update(1, locked);
        Placement moved = new Placement(0, 0, 100, 50);

        assertEquals(locked.withPlacement(moved), changed.detach("c", moved).windows().getLast());
    }

    @Test
    void missingFieldsGetTheirDefaults(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("layout.json");
        Files.writeString(file, """
                {"layout": {
                  "tabs": [{"id": "a", "name": "a", "match": "ALL", "text": "", "startInput": ""}],
                  "windows": []
                }}
                """);

        assertEquals(tab("a"), new LayoutFile(file).read().tab("a"));
    }

    @Test
    void theLastTabStays() {
        Layout single = layout.remove("b").remove("c");

        assertSame(single, single.remove("a"));
    }

    @Test
    void repairsWhatWasEditedByHand() {
        WindowState wrong = new WindowState(List.of("b", "unknown", "b"), "unknown", null, false);
        Layout repaired = new Layout(List.of(tab("a"), tab("b"), tab("b")), List.of(wrong, wrong));

        assertEquals(2, repaired.tabs().size());
        assertEquals(List.of(new WindowState(List.of("b", "a"), "b", null, false)), repaired.windows());
    }

    @Test
    void survivesARestart(@TempDir Path folder) throws IOException {
        Path path = folder.resolve("layout.json");
        LayoutFile file = new LayoutFile(path);
        assertNull(file.read());

        Layout stored = layout.detach("c", PLACE)
                .update(new ChatTab("b", "Händler", TabMatch.REGEX, "^\\[Shop]", "/shop ", true, List.of("shop")));
        file.write(stored);
        assertEquals(stored, file.read());

        for (String damaged : List.of("", "{}", "{\"layout\": {}}", "{\"layout\": {\"tabs\": [{}], \"windows\": []}}")) {
            Files.writeString(path, damaged);
            assertThrows(IOException.class, file::read, damaged);
            assertEquals(damaged, Files.readString(folder.resolve("layout.json.broken")));
        }
    }

    @Test
    void windowsStayAtTheirEdge() {
        Placement corner = Placement.of(new Bounds(200, 92, 200, 92), 400, 200);

        assertEquals(new Bounds(800, 392, 200, 92), corner.bounds(1000, 500));
    }

    @Test
    void windowsFitOnASmallScreen() {
        assertEquals(new Bounds(0, 0, 100, 64), new Placement(1, 1, 500, 500).bounds(100, 80));
    }

    /** Like the chat of the game it ends above the hotbar. */
    @Test
    void sharesFollowTheSizeOfTheScreen() {
        Placement half = Placement.ofShares(1, 1, 0.5, 0.5);

        assertEquals(new Bounds(200, 60, 200, 100), half.bounds(400, 200));
        assertEquals(new Bounds(500, 210, 500, 250), half.bounds(1000, 500));
    }

    static ChatTab tab(String id) {
        return new ChatTab(id, id, TabMatch.ALL, "", "", false, List.of());
    }

}
