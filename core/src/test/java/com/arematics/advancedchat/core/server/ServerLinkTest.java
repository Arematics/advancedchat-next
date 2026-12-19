package com.arematics.advancedchat.core.server;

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
import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.core.FakeScreens;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerLinkTest implements ServerConfigs.Listener {

    private static final String SERVER = "play.example.org";
    private static final String TEAM_TAB = "server:team:chat";

    private final FakeScreens screens = new FakeScreens();
    private final List<String> problems = new ArrayList<>();
    private final List<String> toasts = new ArrayList<>();
    private Layout own = Layout.of(ChatTab.create("Mine"));
    private Map<String, KnownServer> stored = Map.of();
    private @Nullable ServerProfile used;
    private Instant now = Instant.EPOCH;
    private ServerConfigs configs;
    private ServerLink link;

    ServerLinkTest() {
        start();
    }

    @Test
    void nothingIsUsedBeforeThePlayerAgrees() {
        configs.join(SERVER);
        link.receive(config("team", "1", "true"));
        assertNull(used);
        assertTrue(configs.takeQuestion());
        assertFalse(configs.takeQuestion());

        configs.accept(configs.latest(), true, false, false);
        assertEquals(Map.of("time.enabled", "true"), used.config().settings());
        assertNotNull(used.layout().tab(TEAM_TAB));
        assertEquals("Mine", used.layout().tab(used.layout().windows().getFirst().active()).name());

        configs.leave();
        assertNull(used);
    }

    @Test
    void longFilterTextsAreRefused() {
        configs.join(SERVER);
        String config = """
                {"type":"config","id":"team","revision":"1","name":"Team",
                "filters":[{"name":"f","condition":{"text":"a"},"action":{"text":"%s"}}]}""";
        link.receive(config.formatted("b".repeat(1001)));
        assertNull(configs.latest());
        assertEquals(List.of("text is longer than 1000"), problems);

        link.receive(config.formatted("b".repeat(1000)));
        assertNotNull(configs.latest());
    }

    @Test
    void closingTheQuestionAsksAgainNextTimeButDecliningDoesNot() {
        configs.join(SERVER);
        link.receive(config("team", "1", "true"));
        assertTrue(configs.takeQuestion());

        restart();
        link.receive(config("team", "1", "true"));
        assertTrue(configs.takeQuestion());
        configs.decline();

        restart();
        link.receive(config("team", "2", "true"));
        assertFalse(configs.takeQuestion());
        assertNull(used);
        link.receive(config("player", "1", "true"));
        assertEquals(List.of("new"), toasts);
    }

    @Test
    void autoUpdateReplacesChanges() {
        accept(true);
        configs.setChanges(Map.of("time.enabled", "false"));

        link.receive(config("team", "2", "true"));
        assertEquals("2", used.config().revision());
        assertEquals(Map.of(), used.changes());
        assertEquals(List.of("updated"), toasts);
    }

    @Test
    void withoutAutoUpdateThePlayerDecides() {
        accept(false);
        configs.setChanges(Map.of("time.enabled", "false"));

        link.receive(config("team", "2", "true"));
        assertEquals("1", used.config().revision());
        assertEquals(List.of("update"), toasts);
        assertTrue(configs.isUpdateAvailable());

        restart();
        link.receive(config("team", "2", "true"));
        assertTrue(configs.takeQuestion());
        restart();
        link.receive(config("team", "2", "true"));
        assertFalse(configs.takeQuestion());

        configs.accept(configs.latest(), false, true, false);
        assertEquals("2", used.config().revision());
        assertEquals(Map.of("time.enabled", "false"), used.changes());
        assertFalse(configs.isUpdateAvailable());
    }

    @Test
    void thePlayerOnlyAgreesToWhatWasShown() {
        configs.join(SERVER);
        link.receive(config("team", "1", "true"));
        ServerConfig shown = configs.latest();
        link.receive(config("team", "2", "true"));
        configs.accept(shown, false, false, false);
        assertEquals("1", used.config().revision());
        assertTrue(configs.isUpdateAvailable());

        link.receive(config("player", "1", "true"));
        configs.accept(shown, true, false, false);
        assertNull(used);
    }

    @Test
    void eachConfigurationKeepsItsOwnDecision() {
        accept(true);
        link.receive(config("player", "1", "false"));
        assertNull(used);

        link.receive(config("team", "1", "true"));
        assertEquals("team", used.config().id());
        link.receive("{\"type\":\"no_config\"}");
        assertNull(used);
    }

    @Test
    void theKnownConfigurationIsUsedBeforeTheServerAnswers() {
        accept(true);
        restart();

        assertEquals("team", used.config().id());
        assertFalse(configs.isUpdateAvailable());
    }

    @Test
    void tabsStayWhereThePlayerPutsThem() {
        accept(true);
        ChatTab mine = ChatTab.create("Only here");
        Layout changed = used.layout().add(mine, 0).update(used.config().tabs().getFirst().withName("Renamed"));
        assertTrue(configs.setLayout(changed));
        assertEquals(1, own.tabs().size());

        link.receive(config("team", "2", "true"));
        assertNotNull(used.layout().tab(mine.id()));
        assertEquals("Team", used.layout().tab(TEAM_TAB).name());

        link.receive(config("team", "3", "true").replace("\"id\":\"chat\"", "\"id\":\"other\""));
        assertNull(used.layout().tab(TEAM_TAB));
        assertNotNull(used.layout().tab("server:team:other"));
    }

    @Test
    void profilesSurviveARestart(@TempDir Path folder) throws IOException {
        accept(true);
        ServerProfileFile file = new ServerProfileFile(folder.resolve("servers.json"));
        assertEquals(Map.of(), file.read());

        file.write(stored);
        assertEquals(stored, file.read());
    }

    @Test
    void mistakesOfTheServerChangeNothing() {
        accept(true);
        List<String> wrong = List.of(
                "", "[]", "nonsense", "{\"type\":\"config\"}",
                config("../team", "2", "true"), config("team", "2", "true").replace("contains", "everything")
        );
        wrong.forEach(link::receive);

        assertEquals(wrong.size(), problems.size());
        assertEquals("1", used.config().revision());
    }

    @Test
    void unknownSettingsAreLeftOut() {
        configs.join(SERVER);
        link.receive(config("team", "1", "maybe"));

        assertEquals(Map.of(), configs.latest().settings());
        assertTrue(problems.isEmpty());
    }

    @Test
    void tooManyMessagesAreIgnored() {
        accept(true);
        for (int index = 0; index < 50; index++) link.receive("nonsense");
        assertTrue(problems.size() < 25);

        now = now.plusSeconds(1);
        link.receive(config("team", "2", "true"));
        assertEquals("2", used.config().revision());
    }

    @Test
    void theServerBringsItsLook() {
        link.receive(config("team", "0", "true"));
        configs.join(SERVER);
        link.receive(config("team", "1", "true").replace("{\"type\"", "{\"theme\":{\"accent\":\"#28A0FF\",\"border\":\"\"},\"type\""));
        UiTheme theme = configs.latest().theme().toUi(true);
        assertEquals(0xFF28A0FF, theme.accent());
        assertEquals(UiTheme.DEFAULT.background(), theme.background());
        assertNull(theme.border());

        link.receive(config("team", "2", "true").replace("{\"type\"", "{\"theme\":{\"logo\":\"bm8=\"},\"type\""));
        assertEquals("1", configs.latest().revision());
        assertEquals(1, problems.size());
    }

    @Test
    void screenShowsWhatComesAndAsksAboutChanges() {
        configs.join(SERVER);
        link.receive(config("team", "1", "true"));
        openScreen();
        String content = screens.root().toString();
        assertTrue(content.contains("Team") && content.contains("advancedchat.setting.time.enabled"));
        assertFalse(content.contains("id=keep"));

        screens.handler().onChange("auto_update", "false");
        screens.handler().onClick("accept");
        assertFalse(used.autoUpdate());
        assertEquals(0, screens.depth());

        configs.setChanges(Map.of("time.enabled", "false"));
        link.receive(config("team", "2", "true"));
        openScreen();
        assertTrue(screens.root().toString().contains("id=keep"));
        screens.handler().onClick("remove");
        assertNull(used);
    }

    @Test
    void tabsReferToFiltersByName() {
        String tab = "{\"id\":\"shops\",\"name\":\"Shops\",\"match\":\"filter\",\"filters\":[\"%s\"]},{\"id\":\"chat\"";
        configs.join(SERVER);
        link.receive(config("team", "1", "true").replace("{\"id\":\"chat\"", tab.formatted("Nothing")));
        assertEquals(1, problems.size());
        assertNull(configs.latest());

        link.receive(config("team", "1", "true").replace("{\"id\":\"chat\"", tab.formatted("Shop")));
        configs.accept(configs.latest(), true, false, false);
        List<String> filters = used.layout().tab("server:team:shops").filters();
        assertEquals(List.of(used.config().filters().getFirst().id()), filters);
    }

    @Test
    void aLogoNeedsItsOwnYes() {
        configs.join(SERVER);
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
        configs.join(SERVER);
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
        configs.join(SERVER);
        link.receive(withLogo("1", 1));
        ServerConfig shown = configs.latest();
        link.receive(withLogo("2", 2));
        configs.accept(shown, true, false, true);
        assertEquals("2", used.config().revision());
        assertNull(used.look().logo());

        configs.setShowLogo(shown, true);
        assertNull(used.look().logo());
    }

    @Test
    void logosOfOlderFilesStayHidden(@TempDir Path folder) throws IOException {
        configs.join(SERVER);
        link.receive(withLogo("1", 1));
        configs.accept(configs.latest(), true, false, true);
        Path path = folder.resolve("servers.json");
        ServerProfileFile file = new ServerProfileFile(path);
        file.write(stored);
        String text = Files.readString(path);
        String older = text.replaceAll(",\\s*\"showLogo\":\\s*true", "");
        assertFalse(older.equals(text));

        Files.writeString(path, older);
        assertFalse(file.read().get(SERVER).profile("team").showLogo());
    }

    private static String withLogo(String revision, int picture) {
        byte[] png = ByteBuffer.allocate(40)
                .putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(16).putInt(16).putInt(picture)
                .array();
        String theme = "{\"theme\":{\"logo\":\"" + Base64.getEncoder().encodeToString(png) + "\"},\"type\"";
        return config("team", revision, "true").replace("{\"type\"", theme);
    }

    private void openScreen() {
        ConfigScreen.open(screens, configs, (key, arguments) -> key, true);
    }

    private void accept(boolean autoUpdate) {
        configs.join(SERVER);
        link.receive(config("team", "1", "true"));
        configs.accept(configs.latest(), autoUpdate, false, false);
    }

    private void restart() {
        configs.leave();
        start();
        configs.join(SERVER);
    }

    private void start() {
        configs = new ServerConfigs(stored, () -> own, this);
        link = new ServerLink(configs, () -> now, problems::add);
    }

    private static String config(String id, String revision, String time) {
        return """
                {"type":"config","id":"%s","revision":"%s","name":"Setup","settings":{"time.enabled":"%s"},
                "tabs":[{"id":"chat","name":"Team","match":"contains","text":"[Team]"}],
                "filters":[{"name":"Shop","condition":{"text":"shop"},"action":{"color":"#FF0000","notice":"toast"},
                "children":[{"condition":{"text":"o"}}]}]}""".formatted(id, revision, time);
    }

    @Override
    public void use(@Nullable ServerProfile profile) {
        used = profile;
    }

    @Override
    public void save(@NotNull Map<String, KnownServer> servers) {
        stored = Map.copyOf(servers);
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
