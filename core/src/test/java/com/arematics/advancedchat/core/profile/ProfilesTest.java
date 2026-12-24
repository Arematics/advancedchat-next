package com.arematics.advancedchat.core.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Servers.Server;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.FakeClipboard;
import com.arematics.advancedchat.core.FakeScreens;
import com.arematics.advancedchat.core.FixedWidth;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.FreezableChat;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.WindowState;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerLink;
import com.arematics.advancedchat.core.server.ServerWindow;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfilesTest implements Profiles.Listener {

    private static final String SERVER = "play.example.org";
    private static final String TEAM_TAB = "server:team:chat";
    private static final String HELP_TAB = "server:team:help";

    private final FakeScreens screens = new FakeScreens();
    private final List<String> problems = new ArrayList<>();
    private final List<String> toasts = new ArrayList<>();
    private ProfileData stored = new ProfileData(
            List.of(Profile.standard(Map.of(), Layout.of(ChatTab.create("Mine")), List.of())), Map.of(), Set.of()
    );
    private Profile active;
    private @Nullable Profile used;
    private Instant now = Instant.EPOCH;
    private Profiles profiles;
    private ServerLink link;
    private final FakeClipboard clipboard = new FakeClipboard();
    private ProfileSharing sharing;
    private Consumer<String> fileDialog;

    ProfilesTest() {
        start();
    }

    @Test
    void nothingIsUsedBeforeThePlayerAgrees() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        assertNull(used);
        assertTrue(profiles.takeQuestion());
        assertFalse(profiles.takeQuestion());

        profiles.accept(profiles.latest(), true, false, false);
        assertEquals(Map.of("time.enabled", "true"), used.server().config().settings());
        assertNotNull(used.layout().tab(TEAM_TAB));
        assertEquals("", used.layout().tab(used.layout().windows().getFirst().active()).name());

        profiles.leave();
        assertNull(used);
    }

    @Test
    void longFilterTextsAreLeftOut() {
        profiles.join(SERVER);
        String config = """
                {"type":"config","id":"team","revision":"1","name":"Team",
                "filters":[{"name":"f","condition":{"text":"a"},"action":{"text":"%s"}}]}""";
        link.receive(config.formatted("b".repeat(1001)));
        assertEquals(List.of(), profiles.latest().filters());
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().endsWith("text is longer than 1000"));

        link.receive(config.formatted("b".repeat(1000)));
        assertEquals(1, profiles.latest().filters().size());
    }

    @Test
    void closingTheQuestionAsksAgainNextTimeButDecliningDoesNot() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        assertTrue(profiles.takeQuestion());

        restart();
        link.receive(config("team", "1", "true"));
        assertTrue(profiles.takeQuestion());
        profiles.decline();

        restart();
        link.receive(config("team", "2", "true"));
        assertFalse(profiles.takeQuestion());
        assertNull(used);
        link.receive(config("player", "1", "true"));
        assertEquals(List.of("new"), toasts);
    }

    @Test
    void autoUpdateReplacesChanges() {
        accept(true);
        profiles.setSettings(Map.of("time.enabled", "false"));

        link.receive(config("team", "2", "true"));
        assertEquals("2", used.server().config().revision());
        assertEquals(Map.of(), used.settings());
        assertEquals(List.of("updated"), toasts);
    }

    @Test
    void withoutAutoUpdateThePlayerDecides() {
        accept(false);
        profiles.setSettings(Map.of("time.enabled", "false"));

        link.receive(config("team", "2", "true"));
        assertEquals("1", used.server().config().revision());
        assertEquals(List.of("update"), toasts);
        assertTrue(profiles.isUpdateAvailable());

        restart();
        link.receive(config("team", "2", "true"));
        assertTrue(profiles.takeQuestion());
        restart();
        link.receive(config("team", "2", "true"));
        assertFalse(profiles.takeQuestion());

        profiles.accept(profiles.latest(), false, true, false);
        assertEquals("2", used.server().config().revision());
        assertEquals(Map.of("time.enabled", "false"), used.settings());
        assertFalse(profiles.isUpdateAvailable());
    }

    @Test
    void thePlayerOnlyAgreesToWhatWasShown() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        ServerConfig shown = profiles.latest();
        link.receive(config("team", "2", "true"));
        profiles.accept(shown, false, false, false);
        assertEquals("1", used.server().config().revision());
        assertTrue(profiles.isUpdateAvailable());

        link.receive(config("player", "1", "true"));
        profiles.accept(shown, true, false, false);
        assertNull(used);
    }

    @Test
    void eachConfigurationKeepsItsOwnDecision() {
        accept(true);
        link.receive(config("player", "1", "false"));
        assertNull(used);

        link.receive(config("team", "1", "true"));
        assertEquals("team", used.server().config().id());
        link.receive("{\"type\":\"no_config\"}");
        assertNull(used);
    }

    @Test
    void theKnownConfigurationIsUsedBeforeTheServerAnswers() {
        accept(true);
        restart();

        assertEquals("team", used.server().config().id());
        assertFalse(profiles.isUpdateAvailable());
    }

    @Test
    void tabsStayWhereThePlayerPutsThem() {
        accept(true);
        ChatTab mine = ChatTab.create("Only here");
        Layout changed = used.layout().add(mine, 0).update(used.server().config().tabs().getFirst().withName("Renamed"));
        profiles.setLayout(changed);
        assertEquals(1, profiles.all().getFirst().layout().tabs().size());

        link.receive(config("team", "2", "true"));
        assertNotNull(used.layout().tab(mine.id()));
        assertEquals("Team", used.layout().tab(TEAM_TAB).name());

        link.receive(config("team", "3", "true").replace("\"id\":\"chat\"", "\"id\":\"other\""));
        assertNull(used.layout().tab(TEAM_TAB));
        assertNotNull(used.layout().tab("server:team:other"));
    }

    @Test
    void everythingSurvivesARestart(@TempDir Path folder) {
        assertEquals(1, files(folder).read().profiles().size());
        accept(true);
        profiles.create("Work");
        profiles.setSettings(Map.of("time.enabled", "true"));
        files(folder).write(stored);

        assertEquals(stored, files(folder).read());
        assertEquals(List.of(), problems);
    }

    @Test
    void mistakesOfTheServerChangeNothing() {
        accept(true);
        List<String> wrong = List.of(
                "", "[]", "nonsense", "{\"type\":\"config\"}", config("../team", "2", "true"),
                config("team", "2", "true").replace("\"name\":\"Setup\",", "")
        );
        wrong.forEach(link::receive);

        assertEquals(wrong.size(), problems.size());
        assertEquals("1", used.server().config().revision());
    }

    @Test
    void unknownSettingsAreLeftOut() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "maybe"));

        assertEquals(Map.of(), profiles.latest().settings());
        assertTrue(problems.isEmpty());
    }

    @Test
    void tooManyMessagesAreIgnored() {
        accept(true);
        for (int index = 0; index < 50; index++) link.receive("nonsense");
        assertTrue(problems.size() < 25);

        now = now.plusSeconds(1);
        link.receive(config("team", "2", "true"));
        assertEquals("2", used.server().config().revision());
    }

    @Test
    void theServerBringsItsLook() {
        link.receive(config("team", "0", "true"));
        profiles.join(SERVER);
        link.receive(config("team", "1", "true").replace("{\"type\"", "{\"theme\":{\"accent\":\"#28A0FF\",\"border\":\"\"},\"type\""));
        UiTheme theme = profiles.latest().theme().toUi(true);
        assertEquals(0xFF28A0FF, theme.accent());
        assertEquals(UiTheme.DEFAULT.background(), theme.background());
        assertNull(theme.border());

        link.receive(config("team", "2", "true").replace("{\"type\"", "{\"theme\":{\"logo\":\"bm8=\"},\"type\""));
        assertEquals("2", profiles.latest().revision());
        assertNull(profiles.latest().theme().logo());
        assertEquals(1, problems.size());
    }

    @Test
    void screenShowsWhatComesAndAsksAboutChanges() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        openScreen();
        String content = screens.root().toString();
        assertTrue(content.contains("Team") && content.contains("advancedchat.setting.time.enabled"));
        assertFalse(content.contains("id=keep"));

        screens.handler().onChange("auto_update", "false");
        screens.handler().onClick("accept");
        assertFalse(used.server().autoUpdate());
        assertEquals(0, screens.depth());

        profiles.setSettings(Map.of("time.enabled", "false"));
        link.receive(config("team", "2", "true"));
        openScreen();
        assertTrue(screens.root().toString().contains("id=keep"));
        screens.handler().onClick("update");
        assertEquals("2", used.server().config().revision());
    }

    @Test
    void tabsReferToFiltersByName() {
        String tab = "{\"id\":\"shops\",\"name\":\"Shops\",\"match\":\"filter\",\"filters\":[\"%s\"]},{\"id\":\"chat\"";
        profiles.join(SERVER);
        link.receive(config("team", "1", "true").replace("{\"id\":\"chat\"", tab.formatted("Nothing")));
        assertEquals(1, problems.size());
        assertEquals(List.of(TEAM_TAB), profiles.latest().tabs().stream().map(ChatTab::id).toList());

        link.receive(config("team", "1", "true").replace("{\"id\":\"chat\"", tab.formatted("Shop")));
        profiles.accept(profiles.latest(), true, false, false);
        List<String> filters = used.layout().tab("server:team:shops").filters();
        assertEquals(List.of(used.server().config().filters().getFirst().id()), filters);
    }

    @Test
    void theServerBringsWindows() {
        profiles.join(SERVER);
        link.receive(withWindows("1", "{\"width\":50},{\"tabs\":[\"chat\",\"help\"],\"width\":\"40%\"}"));
        profiles.accept(profiles.latest(), true, false, false);
        assertEquals(List.of(TEAM_TAB, HELP_TAB), usedWindows().get(1));
        assertEquals(TEAM_TAB, used.layout().windows().get(1).active());
        assertEquals(0.5, used.layout().windows().getFirst().placement().widthShare());
        assertEquals(0.4, used.layout().windows().get(1).placement().widthShare());
    }

    @Test
    void updatesLeaveTextSizeAndPinsAlone() {
        accept(true);
        profiles.setLayout(used.layout().update(used.layout().tab(TEAM_TAB).withScale(80).withPinned(true)));
        assertFalse(used.isChanged());

        link.receive(config("team", "2", "true"));
        assertEquals(80, used.layout().tab(TEAM_TAB).scale());
        assertTrue(used.layout().tab(TEAM_TAB).pinned());
    }

    @Test
    void windowsOnlyMoveWhenTheServerChangesThem() {
        profiles.join(SERVER);
        String window = "{\"tabs\":[\"chat\",\"help\"]}";
        link.receive(withWindows("1", window));
        profiles.accept(profiles.latest(), true, false, false);
        Layout moved = used.layout().move(HELP_TAB, 0, 1);
        profiles.setLayout(moved);

        link.receive(withWindows("2", window));
        assertEquals(moved.windows(), used.layout().windows());

        link.receive(withWindows("3", "{\"tabs\":[\"chat\",\"help\"],\"y\":0}"));
        assertEquals(List.of(TEAM_TAB, HELP_TAB), usedWindows().get(1));
        assertEquals(0, used.layout().windows().get(1).placement().y());

        link.receive(withWindows("4", ""));
        assertEquals(1, used.layout().windows().size());
    }

    @Test
    void tabsMoveIntoAWindowThatIsNew() {
        profiles.join(SERVER);
        link.receive(withWindows("1", ""));
        profiles.accept(profiles.latest(), true, false, false);
        assertEquals(1, used.layout().windows().size());

        link.receive(withWindows("2", "{\"tabs\":[\"help\"]}"));
        assertEquals(List.of(HELP_TAB), usedWindows().get(1));
    }

    @Test
    void resettingAServerProfileLeavesOnlyWhatTheServerSuggests() {
        accept(true);
        Profile fresh = used;
        ChatTab mine = ChatTab.create("Only here");
        profiles.setLayout(used.layout().add(mine, 0).detach(mine.id(), Placement.ofShares(1, 0, 0.3, 0.3)));
        profiles.setSettings(Map.of("time.enabled", "false"));
        profiles.setFilters(List.of(ChatFilter.create("Here", "here")));
        profiles.reset();
        assertEquals(1, used.layout().windows().size());
        assertEquals(List.of("", "Team"), tabNames());
        assertEquals(Map.of(), used.settings());
        assertEquals(List.of(), used.filters());
        assertEquals(fresh.server(), used.server());
        assertEquals("Mine", profiles.all().getFirst().layout().tabs().getFirst().name());
    }

    @Test
    void resettingAnyOtherProfileBringsTheDefaults() {
        profiles.setSettings(Map.of("time.enabled", "true"));
        profiles.setFilters(List.of(ChatFilter.create("Mine", "mine")));
        profiles.reset();
        assertTrue(active.isStandard());
        assertEquals(List.of(""), active.layout().tabs().stream().map(ChatTab::name).toList());
        assertEquals(Map.of(), active.settings());
        assertEquals(List.of(), active.filters());
    }

    @Test
    void profilesShareNothingAndEveryServerRemembersItsOwn() {
        Profile standard = profiles.active();
        profiles.join(SERVER);
        profiles.create("Work");
        profiles.setSettings(Map.of("time.enabled", "true"));
        profiles.setFilters(List.of(ChatFilter.create("Here", "here")));
        Profile work = profiles.active();

        profiles.leave();
        assertEquals(standard, active);
        profiles.join("other.example.org");
        assertEquals(standard, active);
        profiles.select(work);
        assertEquals(work, active);
        profiles.select(standard);

        restart();
        assertEquals(work, active);
        profiles.delete();
        assertEquals(List.of(standard), profiles.all());
        assertEquals(standard, active);
        profiles.delete();
        assertEquals(1, profiles.all().size());
    }

    @Test
    void theChoiceOfThePlayerIsStrongerThanTheServer() {
        accept(true);
        Profile server = profiles.active();
        profiles.select(profiles.all().getFirst());
        link.receive(config("team", "2", "true"));
        assertNull(used);
        assertEquals(List.of(), toasts);
        assertEquals("2", profiles.profile().server().config().revision());

        restart();
        link.receive(config("team", "2", "true"));
        assertNull(used);
        profiles.select(profiles.profile());
        assertEquals(server.id(), used.id());
        link.receive(config("player", "1", "true"));
        assertNull(used);
        link.receive(config("team", "2", "true"));
        assertNotNull(used);
    }

    @Test
    void aProfileOfAServerCanBeUsedElsewhere() {
        accept(true);
        Profile server = profiles.active();
        profiles.leave();
        profiles.select(server);
        assertEquals(server, used);
        assertNull(profiles.profile());
        profiles.delete();
        assertNull(used);

        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        assertFalse(profiles.takeQuestion());
        assertFalse(profiles.isUndecided());
        profiles.accept(profiles.latest(), true, false, false);
        assertNotNull(used);
    }

    @Test
    void thePageManagesProfiles() {
        ProfilePage page = new ProfilePage(
                profiles, List::of, (key, arguments) -> key + List.of(arguments), sharing, () -> { }, () -> { }
        );
        Map<String, UiNode> replaced = new HashMap<>();
        UiView view = new UiView() {

            @Override
            public void replace(@NotNull String slot, @NotNull UiNode content) {
                replaced.put(slot, content);
            }

            @Override
            public void close() {
            }

        };
        assertFalse(page.content().toString().contains("profile:delete"));
        page.onClick("profile:create", view);
        page.onClick("profile:create", view);
        assertEquals(3, profiles.all().size());
        page.onChange("profile:name", "Work");
        page.onChange("profile:name", " ");
        assertEquals("Work", active().name());
        page.onChange("profile:choice", profiles.all().get(1).name());
        page.onChange("profile:name", "Work");
        assertTrue(page.choice().toString().contains("Work (2)"));
        page.onChange("profile:choice", "Work (2)");
        assertEquals(profiles.all().get(2), active());

        assertEquals(List.of("advancedchat.profile.standard[]", "Work", "Work (2)"), names(page));
        page.onChange("profile:favorite", "Work (2)");
        assertEquals(List.of("Work (2)", "advancedchat.profile.standard[]", "Work"), names(page));
        assertEquals(profiles.all().get(2), active());
        assertFalse(page.content().toString().contains("profile:create"));

        page.onClick("profile:delete", view);
        page.onClick("profile:reset", view);
        page.onClick("profile:delete", view);
        assertEquals(3, profiles.all().size());
        assertTrue(replaced.get("profile:delete").toString().contains("confirm"));
        assertFalse(replaced.get("profile:reset").toString().contains("confirm"));
        page.onClick("profile:delete", view);
        assertEquals(2, profiles.all().size());

        profiles.join(SERVER);
        assertFalse(page.content().toString().contains("id=profile:server,"));
        link.receive(config("team", "1", "true"));
        assertTrue(page.isWaiting());
        assertTrue(page.content().toString().contains("id=profile:server,"));
        profiles.decline();
        assertFalse(page.isWaiting());
        assertTrue(page.content().toString().contains("id=profile:server,"));
    }

    @Test
    void aServerHasExactlyOneProfile() {
        Profile standard = profiles.active();
        profiles.create("Work");
        Profile work = profiles.active();
        profiles.assign(SERVER, true);
        profiles.assign("other.example.org", true);
        assertEquals(work, profiles.usedOn(SERVER));
        assertTrue(profiles.canGiveUp(SERVER));

        profiles.create("Play");
        Profile play = profiles.active();
        profiles.assign(SERVER, true);
        assertEquals(play, profiles.usedOn(SERVER));
        assertEquals(work, profiles.usedOn("other.example.org"));
        profiles.assign(SERVER, false);
        assertEquals(standard, profiles.usedOn(SERVER));
        assertEquals(standard, profiles.usedOn("unknown.example.org"));

        restart();
        assertEquals(standard, active);
        profiles.join("other.example.org");
        assertEquals(work, active);
    }

    @Test
    void theCurrentServerOnlyChangesWithTheChoice() {
        profiles.join(SERVER);
        profiles.create("Work");
        Profile work = profiles.active();
        assertFalse(profiles.canGiveUp(SERVER));
        profiles.assign(SERVER, false);
        assertEquals(work, active);
    }

    @Test
    void givingAServerUpLeadsBackToItsOwnProfile() {
        accept(true);
        Profile server = profiles.active();
        profiles.leave();
        profiles.create("Work");
        profiles.assign(SERVER, true);
        assertEquals("Work", profiles.usedOn(SERVER).name());
        profiles.assign(SERVER, false);
        assertEquals(server.id(), profiles.usedOn(SERVER).id());

        profiles.assign(SERVER, true);
        profiles.select(server);
        profiles.assign(SERVER, true);
        assertEquals(server.id(), profiles.usedOn(SERVER).id());
        assertFalse(profiles.canGiveUp(SERVER));
        profiles.select(profiles.all().getFirst());
        assertEquals(server.id(), profiles.usedOn(SERVER).id());
    }

    @Test
    void aCopyIsIndependent() {
        profiles.create("Work");
        profiles.assign(SERVER, true);
        profiles.setSettings(Map.of("time.enabled", "true"));
        profiles.setFilters(List.of(ChatFilter.create("Here", "here")));
        Profile work = profiles.active();
        profiles.duplicate("Copy");

        assertEquals("Copy", active().name());
        assertEquals(work.settings(), active().settings());
        assertEquals(work.layout(), active().layout());
        assertEquals(work.filters(), active().filters());
        assertEquals(work, profiles.usedOn(SERVER));
        profiles.setSettings(Map.of());
        assertEquals(Map.of("time.enabled", "true"), profiles.all().get(1).settings());
    }

    @Test
    void aCopyOfAServerProfileKeepsItsContentButNoUpdates() {
        accept(true);
        profiles.setSettings(Map.of("look.visible_seconds", "20"));
        profiles.duplicate("Copy");
        Profile copy = active();
        assertNull(copy.server());
        assertEquals(Map.of("time.enabled", "true", "look.visible_seconds", "20"), copy.settings());
        assertEquals(List.of("Shop"), copy.filters().stream().map(ChatFilter::name).toList());
        assertNotNull(copy.layout().tab(TEAM_TAB));

        link.receive(config("team", "2", "false"));
        assertEquals(copy, active());
        assertEquals("2", profiles.profile().server().config().revision());
    }

    @Test
    void profilesAreSharedAndLoaded() {
        ProfilePage page = new ProfilePage(
                profiles, List::of, (key, arguments) -> key + List.of(arguments), sharing, () -> { }, () -> { }
        );
        UiView view = screens.open(ChatText.EMPTY, page.content(), null, null);
        assertFalse(page.onClick("profile:paste", view));
        assertTrue(screens.replaced().get("profile:load_row").toString().contains("load.nothing_copied"));
        assertEquals(1, profiles.all().size());

        profiles.create("Work");
        profiles.setSettings(Map.of("time.enabled", "true"));
        assertFalse(page.onClick("profile:share", view));
        assertTrue(screens.replaced().get("profile:share_row").toString().contains("share.copied"));
        String shared = clipboard.clipboard();
        profiles.delete();
        assertTrue(page.onClick("profile:paste", view));
        assertEquals("Work", active().name());
        assertEquals(Map.of("time.enabled", "true"), active.settings());
        assertEquals(List.of("saved"), toasts);

        page.onClick("profile:file", view);
        assertEquals(2, profiles.all().size());
        fileDialog.accept(null);
        assertTrue(screens.replaced().get("profile:load_row").toString().contains("load.wrong_file"));
        fileDialog.accept(shared);
        assertEquals(List.of("advancedchat.profile.standard[]", "Work", "Work (2)"), names(page));
        assertEquals(profiles.all().getLast(), active);
    }

    @Test
    void theNameOfACopyFits() {
        ProfilePage page = new ProfilePage(
                profiles, List::of, (key, arguments) -> "Copy of " + arguments[0], sharing, () -> { }, () -> { }
        );
        profiles.create("x".repeat(Profile.MAX_NAME));
        page.onClick("profile:duplicate", null);
        assertEquals("Copy of " + "x".repeat(32), active().name());
    }

    @Test
    void aDeletedProfileLeavesNoServersBehind() {
        profiles.create("Work");
        profiles.assign(SERVER, true);
        assertEquals(Set.of("", SERVER), profiles.assigned());
        profiles.delete();
        assertEquals(Set.of(), profiles.assigned());
        assertTrue(profiles.usedOn(SERVER).isStandard());
    }

    @Test
    void theServerListShowsWhoUsesWhat() {
        profiles.create("Work");
        profiles.assign(SERVER, true);
        profiles.assign("direct.example.org", true);
        profiles.create("Play");
        List<Server> listed = List.of(
                new Server("Example", SERVER, null), new Server("Again", SERVER, null),
                new Server("Free", "free.example.org", null)
        );
        List<String> changes = new ArrayList<>();
        ServersScreen.open(screens, profiles, () -> listed, ProfilesTest::translate, () -> changes.add("changed"));

        String content = screens.root().toString();
        assertFalse(content.contains("Again"));
        assertTrue(content.contains("direct.example.org"));
        assertTrue(content.contains("used_by[Work]") && content.contains("used_by[advancedchat.profile.standard[]]"));
        assertFalse(content.contains("id=server:,"));

        screens.handler().onChange("server:" + SERVER, "true");
        assertEquals("Play", profiles.usedOn(SERVER).name());
        assertFalse(screens.replaced().get("row:" + SERVER).toString().contains("used_by"));
        screens.handler().onChange("server:" + SERVER, "false");
        String row = screens.replaced().get("row:" + SERVER).toString();
        assertTrue(row.contains("used_by[advancedchat.profile.standard"));
        assertEquals(2, changes.size());
    }

    @Test
    void thePageNamesTheServersOfAProfile() {
        List<Server> listed = List.of(
                new Server("One", "1", null), new Server("Two", "2", null), new Server("Three", "3", null)
        );
        ProfilePage page = new ProfilePage(profiles, () -> listed, ProfilesTest::translate, sharing, () -> { }, () -> { });
        assertTrue(page.content().toString().contains("single_player[], One, Two, servers.more[1]"));
        profiles.create("Work");
        profiles.assign("2", true);
        assertTrue(page.content().toString().contains("single_player[], Two"));
    }

    private static String translate(String key, Object... arguments) {
        return key.replace("advancedchat.servers.", "").replace("advancedchat.profile.servers", "servers")
               + List.of(arguments);
    }

    private static List<String> names(ProfilePage page) {
        return ((UiNode.Picker) page.choice()).names();
    }

    @Test
    void favoritesAreStored(@TempDir Path folder) {
        ProfileFiles files = new ProfileFiles(folder, (name, exception) -> problems.add(name));
        profiles.create("Work");
        profiles.toggleFavorite(active());
        profiles.toggleFavorite(profiles.all().getFirst());
        profiles.toggleFavorite(profiles.all().getFirst());
        files.write(new ProfileData(profiles.all(), Map.of(), Set.of(active().id())));
        assertTrue(profiles.isFavorite(active()));
        assertFalse(profiles.isFavorite(profiles.all().getFirst()));
        assertEquals(Set.of(active().id()), files.read().favorites());
    }

    @Test
    void favoritesAreUsedOneAfterAnother() {
        assertNull(profiles.selectNextFavorite());
        profiles.create("Work");
        profiles.create("Other");
        profiles.create("Play");
        profiles.toggleFavorite(profiles.all().get(1));
        profiles.toggleFavorite(profiles.all().get(3));

        assertEquals("Work", profiles.selectNextFavorite().name());
        assertEquals("Play", profiles.selectNextFavorite().name());
        profiles.select(profiles.all().get(2));
        assertEquals("Work", profiles.selectNextFavorite().name());
    }

    @Test
    void filesWithoutFavoritesAreRead(@TempDir Path folder) throws IOException {
        String others = "{\"profiles\":{\"profiles\":[],\"servers\":{\"old\":{\"declined\":[]}}}}";
        Files.writeString(folder.resolve("profiles.json"), others);
        ProfileFiles files = new ProfileFiles(folder, (name, exception) -> problems.add(name));

        ProfileData read = files.read();
        assertEquals(Set.of("old"), read.servers().keySet());
        assertEquals(Set.of(), read.favorites());
        assertTrue(problems.isEmpty());
    }

    @Test
    void wrongWindowsAreLeftOut() {
        profiles.join(SERVER);
        List<String> wrong = List.of(
                "{\"tabs\":[\"nothing\"]}", "{\"tabs\":[\"chat\"]},{\"tabs\":[\"chat\"]}", "{},{}",
                "{\"tabs\":[\"chat\"],\"width\":101}", "{\"tabs\":[\"chat\"],\"x\":\"NaN\"}",
                "{\"tabs\":[\"chat\"],\"y\":\"top\"}"
        );
        for (String windows : wrong) {
            link.receive(withWindows("1", windows));
            assertTrue(profiles.latest().windows().size() < 2, windows);
            assertEquals(2, profiles.latest().tabs().size());
        }
        assertEquals(wrong.size(), problems.size());
    }

    @Test
    void aNewerServerOnlyLosesWhatIsUnknown() {
        profiles.join(SERVER);
        String mentions = "{\"id\":\"mentions\",\"name\":\"Mentions\",\"match\":\"mentions\"},{\"id\":\"chat\"";
        String fuzzy = "\"filters\":[{\"name\":\"Typos\",\"condition\":{\"match\":\"fuzzy\"}},";
        link.receive(withWindows("1", "{\"tabs\":[\"mentions\"]},{\"tabs\":[\"mentions\",\"help\"]}")
                .replace("{\"id\":\"chat\"", mentions).replace("\"filters\":[", fuzzy)
                .replace("\"condition\":{\"text\":\"o\"}", "\"condition\":{\"match\":\"fuzzy\"}")
                .replace("\"type\"", "\"theme\":{\"accent\":\"rainbow\",\"border\":\"#335577\"},\"macros\":[],\"type\""));

        ServerConfig config = profiles.latest();
        assertEquals(List.of("server:team:help", TEAM_TAB), config.tabs().stream().map(ChatTab::id).toList());
        assertEquals(List.of("Shop"), config.filters().stream().map(ChatFilter::name).toList());
        assertEquals(List.of(), config.filters().getFirst().children());
        assertEquals(List.of(List.of("server:team:help")), config.windows().stream().map(ServerWindow::tabs).toList());
        assertNull(config.theme().accent());
        assertEquals("#335577", config.theme().border());
        assertEquals(1, problems.size());
    }

    @Test
    void anUpdateOfTheModBringsWhatWasLeftOut() {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true").replace("contains", "mentions"));
        profiles.accept(profiles.latest(), true, false, false);
        assertNull(used.layout().tab(TEAM_TAB));

        restart();
        link.receive(config("team", "1", "true"));
        assertNotNull(used.layout().tab(TEAM_TAB));
    }

    @Test
    void aDamagedProfileDoesNotTakeTheOthersWithIt(@TempDir Path folder) throws IOException {
        profiles.create("Work");
        profiles.create("Play");
        files(folder).write(stored);
        Path file = folder.resolve("profiles.json");
        String before = Files.readString(file);
        Files.writeString(file, before.replaceFirst("\"layout\"", "\"arrangement\""));

        ProfileData read = files(folder).read();
        assertEquals(List.of("", "Play"), read.profiles().stream().map(Profile::name).toList());
        assertEquals(stored.servers(), read.servers());
        assertEquals(List.of("profiles"), problems);
        assertTrue(Files.readString(folder.resolve("profiles.json.broken")).contains("Work"));
    }

    @Test
    void aTabOfANewerVersionShowsEverything(@TempDir Path folder) throws IOException {
        profiles.create("Work");
        files(folder).write(stored);
        Path file = folder.resolve("profiles.json");
        Files.writeString(file, Files.readString(file).replace("\"ALL\"", "\"MENTIONS\""));

        assertEquals(stored, files(folder).read());
        assertEquals(List.of(), problems);
    }

    @Test
    void damagedFilesOnlyLoseTheirOwnPart(@TempDir Path folder) throws IOException {
        accept(true);
        profiles.setFilters(List.of(ChatFilter.create("Here", "here")));
        files(folder).write(stored);
        assertEquals(List.of(), problems);

        Files.writeString(folder.resolve("profiles.json"), "nonsense");
        ProfileData read = files(folder).read();
        assertEquals(stored.profiles().subList(0, 1), read.profiles());
        assertEquals(List.of("profiles"), problems);
        assertTrue(Files.exists(folder.resolve("profiles.json.broken")));
    }

    @Test
    void aLogoNeedsItsOwnYes() {
        profiles.join(SERVER);
        link.receive(withLogo("1", 1));
        openScreen();
        assertTrue(screens.root().toString().contains("id=logo"));
        screens.handler().onClick("accept");
        assertNull(used.look().logo());

        openScreen();
        screens.handler().onChange("logo", "true");
        assertNotNull(used.look().logo());
        screens.handler().onChange("logo", "false");
        assertNull(used.look().logo());
    }

    @Test
    void anotherLogoAsksAgain() {
        profiles.join(SERVER);
        link.receive(withLogo("1", 1));
        openScreen();
        screens.handler().onChange("logo", "true");
        assertNull(used);
        screens.handler().onClick("accept");
        assertNotNull(used.look().logo());

        link.receive(withLogo("2", 1));
        assertNotNull(used.look().logo());
        link.receive(withLogo("3", 2));
        assertNull(used.look().logo());
        assertEquals(List.of("updated", "new_logo"), toasts);
    }

    @Test
    void theYesOnlyCountsForTheLogoThatWasShown() {
        profiles.join(SERVER);
        link.receive(withLogo("1", 1));
        ServerConfig shown = profiles.latest();
        link.receive(withLogo("2", 2));
        profiles.accept(shown, true, false, true);
        assertEquals("2", used.server().config().revision());
        assertNull(used.look().logo());

        profiles.setShowLogo(shown, true);
        assertNull(used.look().logo());
    }

    private ProfileFiles files(Path folder) {
        return new ProfileFiles(folder, (name, exception) -> problems.add(name));
    }

    private Profile active() {
        return profiles.active();
    }

    private List<String> tabNames() {
        return used.layout().tabs().stream().map(ChatTab::name).toList();
    }

    private List<List<String>> usedWindows() {
        return used.layout().windows().stream().map(WindowState::tabs).toList();
    }

    private static String withWindows(String revision, String windows) {
        String help = "\"tabs\":[{\"id\":\"help\",\"name\":\"Help\"},";
        return config("team", revision, "true").replace("\"tabs\":[", "\"windows\":[" + windows + "]," + help);
    }

    private static String withLogo(String revision, int picture) {
        byte[] png = ByteBuffer.allocate(40)
                .putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(16).putInt(16).putInt(picture)
                .array();
        String theme = "{\"theme\":{\"logo\":\"" + Base64.getEncoder().encodeToString(png) + "\"},\"type\"";
        return config("team", revision, "true").replace("{\"type\"", theme);
    }

    private void openScreen() {
        Translator translator = (key, arguments) -> key;
        SetupPreview preview = new SetupPreview(new FixedWidth(), name -> null, translator);
        ServerConfig any = Objects.requireNonNull(profiles.latest());
        FreezableChat chat = new FreezableChat(preview.of(any, SERVER, true));
        ConfigScreen.open(screens, profiles, chat, preview, translator, true);
    }

    private void accept(boolean autoUpdate) {
        profiles.join(SERVER);
        link.receive(config("team", "1", "true"));
        profiles.accept(profiles.latest(), autoUpdate, false, false);
    }

    private void restart() {
        profiles.leave();
        start();
        profiles.join(SERVER);
    }

    private void start() {
        profiles = new Profiles(stored, this);
        use(profiles.active());
        sharing = new ProfileSharing(
                profiles, clipboard, (maxBytes, onChosen) -> fileDialog = onChosen, () -> toasts.add("saved")
        );
        link = new ServerLink(profiles, () -> now, problems::add);
    }

    private static String config(String id, String revision, String time) {
        return """
                {"type":"config","id":"%s","revision":"%s","name":"Setup","settings":{"time.enabled":"%s"},
                "tabs":[{"id":"chat","name":"Team","match":"contains","text":"[Team]"}],
                "filters":[{"name":"Shop","condition":{"text":"shop"},"action":{"color":"#FF0000","notice":"toast"},
                "children":[{"condition":{"text":"o"}}]}]}""".formatted(id, revision, time);
    }

    @Override
    public void use(@NotNull Profile profile) {
        active = profile;
        used = profile.server() == null ? null : profile;
    }

    @Override
    public void save(@NotNull ProfileData data) {
        stored = data;
        Profile changed = profiles == null ? null : profiles.active();
        if (changed != null && used != null && changed.id().equals(used.id())) used = changed;
    }

    @Override
    public void updated(@NotNull ServerConfig config, boolean newLogo) {
        toasts.add(newLogo ? "new_logo" : "updated");
    }

    @Override
    public void offered(@NotNull ServerConfig config, boolean update) {
        toasts.add(update ? "update" : "new");
    }

}
