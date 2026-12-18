package com.arematics.advancedchat.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ChatSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SettingsScreenTest {

    private final Settings settings = new Settings();
    private final FakeScreens screens = new FakeScreens();
    private boolean closed;

    @BeforeEach
    void setUp() {
        SettingsScreen.open(
                screens, ChatSettings.PAGES, settings, (key, arguments) -> key, new OneWide(), () -> closed = true
        );
    }

    @Test
    void changingAValueKeepsTheControlAndOffersReset() {
        screens.handler.onChange("look.visible_seconds", "20");

        assertEquals(20, settings.get(ChatSettings.VISIBLE_SECONDS));
        assertTrue(screens.replaced.get("status:look.visible_seconds") instanceof UiNode.Button);
        assertFalse(screens.replaced.containsKey("row:look.visible_seconds"));
    }

    @Test
    void resetAndUndo() {
        screens.handler.onChange("look.visible_seconds", "20");

        screens.handler.onClick("reset:look.visible_seconds");
        assertEquals(Layer.DEFAULT, settings.origin(ChatSettings.VISIBLE_SECONDS));
        assertTrue(screens.replaced.containsKey("row:look.visible_seconds"));

        screens.handler.onClick("undo");
        assertEquals(Layer.DEFAULT, settings.origin(ChatSettings.VISIBLE_SECONDS));
    }

    @Test
    void searchLooksThroughAllPages() {
        screens.handler.onChange("search", "TIME.color");
        assertEquals(List.of("row:time.color"), optionIds());

        screens.handler.onClick("page:history");
        assertEquals(ChatSettings.PAGES.getLast().settings().size(), optionIds().size());
    }

    @Test
    void closingIsReported() {
        screens.handler.onClose();

        assertTrue(closed);
    }

    private List<String> optionIds() {
        UiNode.Group options = (UiNode.Group) screens.replaced.get("options");
        return options.children().stream().map(row -> ((UiNode.Slot) row).id()).toList();
    }

    private static class FakeScreens implements UiScreens, UiView {

        private final Map<String, UiNode> replaced = new HashMap<>();
        private UiHandler handler;

        @Override
        public UiView open(ChatText title, UiNode root, UiHandler handler) {
            this.handler = handler;
            return this;
        }

        @Override
        public void replace(String slot, UiNode content) {
            replaced.put(slot, content);
        }

        @Override
        public void close() {
            handler.onClose();
        }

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
