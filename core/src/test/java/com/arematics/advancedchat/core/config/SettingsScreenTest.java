package com.arematics.advancedchat.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.FakeClipboard;
import com.arematics.advancedchat.core.FakeScreens;
import com.arematics.advancedchat.core.profile.Profile;
import com.arematics.advancedchat.core.profile.ProfileData;
import com.arematics.advancedchat.core.profile.ProfilePage;
import com.arematics.advancedchat.core.profile.ProfileSharing;
import com.arematics.advancedchat.core.profile.Profiles;
import com.arematics.advancedchat.core.server.ServerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SettingsScreenTest {

    private final Settings settings = new Settings();
    private final FakeScreens screens = new FakeScreens();
    private final Profiles profiles = new Profiles(
            new ProfileData(List.of(Profile.standard(Map.of(), null, List.of())), Map.of(), Set.of()), new Nobody()
    );
    private boolean closed;
    private boolean opened;

    @BeforeEach
    void setUp() {
        ProfileSharing sharing = new ProfileSharing(
                profiles, new FakeClipboard(), (maxBytes, onChosen) -> { }, () -> { }
        );
        ProfilePage page = new ProfilePage(profiles, List::of, (key, arguments) -> key, sharing, () -> { }, () -> { });
        SettingsScreen.open(
                screens, page, ChatSettings.PAGES,
                List.of(new SettingsLink("extra", "input", () -> opened = true)), settings,
                (key, arguments) -> key, new OneWide(), "Steve", () -> closed = true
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

    @Test
    void theProfileHasItsOwnPage() {
        screens.handler().onClick("profile:create");
        assertTrue(closed);
        assertEquals(2, profiles.all().size());
        assertTrue(screens.replaced().get("options").toString().contains("profile:delete"));

        UiNode options = screens.replaced().get("options");
        screens.handler().onChange("profile:name", "Work");
        assertSame(options, screens.replaced().get("options"));
        assertTrue(screens.replaced().get("profiles").toString().contains("Work"));
    }

    @Test
    void anotherPageForgetsTheQuestion() {
        screens.handler().onClick("profile:create");
        screens.handler().onClick("profile:delete");
        screens.handler().onClick("page:look");
        screens.handler().onClick("profile:delete");
        assertEquals(2, profiles.all().size());
        screens.handler().onClick("profile:delete");
        assertEquals(1, profiles.all().size());
    }

    private List<String> optionIds() {
        UiNode.Group options = (UiNode.Group) screens.replaced().get("options");
        return options.children().stream().map(row -> ((UiNode.Slot) row).id()).toList();
    }

    private static class Nobody implements Profiles.Listener {

        @Override
        public void use(Profile profile) {
        }

        @Override
        public void save(ProfileData data) {
        }

        @Override
        public void updated(ServerConfig config, boolean newLogo) {
        }

        @Override
        public void offered(ServerConfig config, boolean update) {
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
