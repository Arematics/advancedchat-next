package com.arematics.advancedchat.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.FakeScreens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SettingsScreenTest {

    private final Settings settings = new Settings();
    private final FakeScreens screens = new FakeScreens();
    private boolean closed;
    private boolean opened;

    @BeforeEach
    void setUp() {
        SettingsScreen.open(
                screens, ChatSettings.PAGES, List.of(new SettingsLink("extra", "input", () -> opened = true)), settings, (key, arguments) -> key, new OneWide(), () -> closed = true
        );
    }

    @Test
    void changingAValueKeepsTheControlAndOffersReset() {
        screens.handler().onChange("look.visible_seconds", "20");

        assertEquals(20, settings.get(ChatSettings.VISIBLE_SECONDS));
        assertTrue(screens.replaced().get("status:look.visible_seconds") instanceof UiNode.Button);
        assertFalse(screens.replaced().containsKey("row:look.visible_seconds"));
    }

    @Test
    void resetAndUndo() {
        screens.handler().onChange("look.visible_seconds", "20");

        screens.handler().onClick("reset:look.visible_seconds");
        assertEquals(Layer.DEFAULT, settings.origin(ChatSettings.VISIBLE_SECONDS));
        assertTrue(screens.replaced().containsKey("row:look.visible_seconds"));

        screens.handler().onClick("undo");
        assertEquals(Layer.DEFAULT, settings.origin(ChatSettings.VISIBLE_SECONDS));
    }

    @Test
    void searchLooksThroughAllPages() {
        screens.handler().onChange("search", "TIME.color");
        assertEquals(List.of("row:time.color"), optionIds());

        screens.handler().onClick("page:history");
        assertEquals(ChatSettings.PAGES.getLast().settings().size(), optionIds().size());
    }

    @Test
    void linkIsShownOnItsPageAndFoundBySearching() {
        screens.handler().onClick("page:input");
        assertTrue(screens.replaced().get("options").toString().contains("link:extra"));
        screens.handler().onClick("page:history");
        assertFalse(screens.replaced().get("options").toString().contains("link:extra"));
        screens.handler().onChange("search", "PAGE.EXTRA");
        assertTrue(screens.replaced().get("options").toString().contains("link:extra"));

        screens.handler().onClick("link:extra");
        assertTrue(opened);
    }

    @Test
    void mistakesInAPatternKeepTheLastCorrectOne() {
        screens.handler().onChange("players.pattern", "(a)");
        screens.handler().onChange("players.pattern", "(a)(");

        assertEquals("(a)", settings.get(ChatSettings.SENDER_PATTERN));
        assertTrue(screens.replaced().get("status:players.pattern") instanceof UiNode.Sized);
    }

    @Test
    void closingIsReported() {
        screens.handler().onClose();

        assertTrue(closed);
    }

    private List<String> optionIds() {
        UiNode.Group options = (UiNode.Group) screens.replaced().get("options");
        return options.children().stream().map(row -> ((UiNode.Slot) row).id()).toList();
    }

    private static class OneWide implements TextMeasurer {

        @Override
        public int width(String content, TextStyle style) {
            return content.length();
        }

        @Override
        public int lineHeight() {
            return 9;
        }

    }

}
