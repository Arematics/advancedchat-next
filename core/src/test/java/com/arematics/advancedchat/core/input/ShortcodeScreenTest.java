package com.arematics.advancedchat.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.core.FakeScreens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShortcodeScreenTest {

    private static final Shortcode ONE = new Shortcode("one", "1");
    private static final Shortcode TWO = new Shortcode("two", "2");

    private final FakeScreens screens = new FakeScreens();
    private List<Shortcode> stored = List.of(ONE, TWO);

    @BeforeEach
    void setUp() {
        ShortcodeScreen.open(screens, (key, arguments) -> key, stored, changed -> stored = changed);
    }

    @Test
    void newOnesCountOnceTheyAreFinished() {
        screens.handler().onClick("new");
        screens.handler().onChange("name:2", "three");
        assertEquals(List.of(ONE, TWO), stored);

        screens.handler().onChange("text:2", "3");
        assertEquals(List.of(new Shortcode("three", "3"), ONE, TWO), stored);
    }

    @Test
    void mistakesAreShownAndLeftOut() {
        screens.handler().onChange("name:1", "one");
        assertEquals(List.of(ONE), stored);
        assertEquals("advancedchat.shortcode.taken", status(1));

        screens.handler().onChange("name:1", "Not OK");
        assertEquals("advancedchat.shortcode.invalid", status(1));

        screens.handler().onChange("name:0", "first");
        screens.handler().onChange("name:1", "one");
        assertEquals(":one:", status(1));
        assertEquals(2, stored.size());
    }

    @Test
    void deletingAndAddingDefaults() {
        screens.handler().onClick("delete:0");
        assertEquals(List.of(TWO), stored);

        screens.handler().onClick("defaults");
        screens.handler().onClick("defaults");
        assertEquals(1 + Shortcode.DEFAULTS.size(), stored.size());
    }

    @Test
    void fileKeepsAnEmptyListAndRefusesWrongOnes(@TempDir Path folder) throws IOException {
        Path path = folder.resolve("shortcodes.json");
        ShortcodeFile file = new ShortcodeFile(path);
        assertEquals(Shortcode.DEFAULTS, file.read());

        file.write(List.of());
        assertTrue(file.read().isEmpty());
        file.write(Shortcode.DEFAULTS);
        assertEquals(Shortcode.DEFAULTS, file.read());

        Files.writeString(path, "{\"shortcodes\": [{\"name\": \"NOT OK\", \"text\": \"x\"}]}");
        assertThrows(IOException.class, file::read);
    }

    private String status(int row) {
        return ((UiNode.Label) screens.replaced().get("status:" + row)).text().plain();
    }

}
