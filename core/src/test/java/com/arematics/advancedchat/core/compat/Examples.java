package com.arematics.advancedchat.core.compat;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterAction;
import com.arematics.advancedchat.core.filter.FilterCondition;
import com.arematics.advancedchat.core.filter.FilterMatch;
import com.arematics.advancedchat.core.filter.FilterSource;
import com.arematics.advancedchat.core.filter.Notice;
import com.arematics.advancedchat.core.filter.Replacement;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.arematics.advancedchat.core.layout.WindowState;
import com.arematics.advancedchat.core.profile.Profile;
import com.arematics.advancedchat.core.profile.ProfileData;
import com.arematics.advancedchat.core.profile.ProfileFiles;
import com.arematics.advancedchat.core.profile.Profiles;
import com.arematics.advancedchat.core.server.ConfigReader;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerLink;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

/** Writes what this version sends and stores, with everything it knows. Later versions have to read it. */
final class Examples {

    static final String SETUP = "setup.json";
    static final String UNDERSTOOD = "understood.json";
    static final String SETTINGS = "settings.json";
    static final String PROFILES = "profiles";
    static final String SERVER = "play.example.org";

    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private Examples() {
    }

    /** For the task writeExamples, with the folder to write to. */
    public static void main(String[] args) throws IOException {
        write(Path.of(args[0]));
    }

    static void write(@NotNull Path folder) throws IOException {
        Files.createDirectories(folder);
        JsonObject setup = setup();
        ServerConfig config = new ConfigReader().read(setup);
        write(folder.resolve(SETUP), setup);
        write(folder.resolve(UNDERSTOOD), GSON.toJsonTree(config));
        write(folder.resolve(SETTINGS), GSON.toJsonTree(settingValues()));
        profileFiles(folder.resolve(PROFILES)).write(profiles(setup));
    }

    static @NotNull ProfileFiles profileFiles(@NotNull Path folder) {
        return new ProfileFiles(folder, (name, exception) -> {
            throw new AssertionError(name, exception);
        });
    }

    private static void write(Path file, JsonElement content) throws IOException {
        Files.writeString(file, GSON.toJson(content) + "\n");
    }

    /** @return valid values of every setting, all of them if it is a choice */
    private static Map<String, List<String>> settingValues() {
        Map<String, List<String>> values = new LinkedHashMap<>();
        ChatSettings.PAGES.forEach(page -> page.settings().forEach(setting ->
                values.put(setting.key(), valuesOf(setting))));
        return values;
    }

    private static <T> List<String> valuesOf(Setting<T> setting) {
        return switch (setting.type()) {
            case SettingType.Toggle() -> List.of("true", "false");
            case SettingType.Number(int min, int max, int step) -> List.of(String.valueOf(min), String.valueOf(max));
            case SettingType.Color() -> List.of("#12ABef");
            case SettingType.Pattern(int maxLength) -> List.of("", "(?<name>\\w+): ");
            case SettingType.Choice(List<String> options) -> options;
        };
    }

    private static JsonObject setup() {
        JsonObject setup = new JsonObject();
        setup.addProperty("type", "config");
        setup.addProperty("id", "team");
        setup.addProperty("revision", "1");
        setup.addProperty("name", "Team");
        setup.addProperty("description", "Everything a setup can contain");
        setup.add("theme", theme());
        setup.add("settings", GSON.toJsonTree(settings()));
        setup.add("filters", setupFilters());
        setup.add("tabs", setupTabs());
        setup.add("windows", setupWindows());
        setup.add("examples", GSON.toJsonTree(List.of("&c[Team] &fAlex: Hello", "The server restarts")));
        return setup;
    }

    private static Map<String, String> settings() {
        Map<String, String> settings = new LinkedHashMap<>();
        settingValues().forEach((key, values) -> settings.put(key, values.getLast()));
        return settings;
    }

    private static JsonObject theme() {
        byte[] logo = ByteBuffer.allocate(40)
                .putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(16).putInt(16)
                .array();
        JsonObject theme = new JsonObject();
        theme.addProperty("accent", "#22CC88");
        theme.addProperty("background", "#101418");
        theme.addProperty("border", "#335577");
        theme.addProperty("logo", Base64.getEncoder().encodeToString(logo));
        return theme;
    }

    private static JsonArray setupTabs() {
        JsonArray tabs = new JsonArray();
        for (TabMatch match : TabMatch.values()) {
            JsonObject tab = new JsonObject();
            tab.addProperty("id", lower(match));
            tab.addProperty("name", "Tab " + lower(match));
            tab.addProperty("match", lower(match));
            tab.addProperty("text", "[Team]");
            tab.addProperty("startInput", "/team ");
            tab.addProperty("exclusive", true);
            tab.add("filters", GSON.toJsonTree(List.of("Filter 0")));
            tabs.add(tab);
        }
        return tabs;
    }

    private static JsonArray setupWindows() {
        JsonObject main = new JsonObject();
        main.addProperty("width", 48);
        main.addProperty("height", "45%");
        JsonObject other = new JsonObject();
        other.add("tabs", GSON.toJsonTree(List.of(lower(TabMatch.ALL), lower(TabMatch.FILTER))));
        other.addProperty("x", 100);
        other.addProperty("y", 50.5);
        other.addProperty("width", 38);
        other.addProperty("height", 30);
        JsonArray windows = new JsonArray();
        windows.add(main);
        windows.add(other);
        return windows;
    }

    /** Servers write colors and choices in another way than the files of the player. */
    private static JsonArray setupFilters() {
        JsonArray written = new JsonArray();
        filters().forEach(filter -> written.add(setupFilter(filter)));
        return written;
    }

    private static JsonObject setupFilter(ChatFilter filter) {
        JsonObject written = new JsonObject();
        written.addProperty("name", filter.name());
        JsonObject condition = GSON.toJsonTree(filter.condition()).getAsJsonObject();
        condition.addProperty("match", lower(filter.condition().match()));
        condition.addProperty("source", lower(filter.condition().source()));
        written.add("condition", condition);
        JsonObject action = GSON.toJsonTree(filter.action()).getAsJsonObject();
        action.addProperty("replacement", lower(filter.action().replacement()));
        action.addProperty("notice", lower(filter.action().notice()));
        if (action.has("color")) action.addProperty("color", "#FF0000");
        if (action.has("background")) action.addProperty("background", "#00FF00");
        written.add("action", action);
        JsonArray children = new JsonArray();
        filter.children().forEach(child -> children.add(setupFilter(child)));
        written.add("children", children);
        return written;
    }

    /** @return filters that together use every choice there is */
    private static List<ChatFilter> filters() {
        List<ChatFilter> filters = new ArrayList<>();
        int count = Math.max(
                Math.max(FilterMatch.values().length, FilterSource.values().length),
                Math.max(Replacement.values().length, Notice.values().length)
        );
        for (int index = 0; index < count; index++) {
            ChatFilter child = filter("child" + index, "Child " + index, index, List.of());
            filters.add(filter("filter" + index, "Filter " + index, index, List.of(child)));
        }
        return filters;
    }

    private static ChatFilter filter(String id, String name, int index, List<ChatFilter> children) {
        boolean isFirst = index == 0;
        FilterCondition condition = new FilterCondition(
                pick(FilterMatch.values(), index), "shop", isFirst,
                pick(FilterSource.values(), index), "Alex", "example"
        );
        FilterAction action = new FilterAction(
                pick(Replacement.values(), index), "Store", isFirst ? 0xFF0000 : null, isFirst,
                isFirst ? 0x00FF00 : null, pick(Notice.values(), index), "block.note_block.bell", isFirst
        );
        return new ChatFilter(id, name, isFirst, condition, action, children);
    }

    private static ProfileData profiles(JsonObject setup) {
        Profile standard = Profile.standard(settings(), layout(), filters());
        Stored stored = new Stored(new ProfileData(List.of(standard), Map.of(), Set.of()));
        Profiles profiles = new Profiles(stored.data, stored);
        ServerLink link = new ServerLink(profiles, InstantSource.system(), problem -> {
            throw new AssertionError(problem);
        });

        profiles.join(SERVER);
        link.receive(setup.toString());
        profiles.accept(profiles.latest(), true, false, true);
        profiles.join("other.example.org");
        profiles.create("Work");
        profiles.setSettings(settings());
        profiles.setLayout(layout());
        profiles.setFilters(filters());
        profiles.toggleFavorite(profiles.active());
        JsonObject declined = setup.deepCopy();
        declined.addProperty("id", "player");
        link.receive(declined.toString());
        profiles.decline();
        return stored.data;
    }

    private static Layout layout() {
        List<ChatTab> tabs = new ArrayList<>();
        for (TabMatch match : TabMatch.values()) {
            boolean isFirst = tabs.isEmpty();
            tabs.add(new ChatTab(
                    "tab" + match.ordinal(), "Tab " + lower(match), match, "[Team]", "/team ", isFirst,
                    List.of("filter0"), isFirst ? 150 : 100, isFirst
            ));
        }
        List<String> ids = tabs.stream().map(ChatTab::id).toList();
        return new Layout(tabs, List.of(
                new WindowState(ids.subList(0, 2), ids.get(1), null, false),
                new WindowState(ids.subList(2, 3), ids.get(2), new Placement(0.25, 0.5, 200, 90), true),
                new WindowState(ids.subList(3, ids.size()), ids.get(3), Placement.ofShares(1, 1, 0.4, 0.3), false)
        ));
    }

    private static <E> E pick(E[] values, int index) {
        return values[index % values.length];
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase();
    }

    private static class Stored implements Profiles.Listener {

        private ProfileData data;

        private Stored(ProfileData data) {
            this.data = data;
        }

        @Override
        public void use(@NotNull Profile profile) {
        }

        @Override
        public void save(@NotNull ProfileData data) {
            this.data = data;
        }

        @Override
        public void updated(@NotNull ServerConfig config, boolean newLogo) {
        }

        @Override
        public void offered(@NotNull ServerConfig config, boolean isUpdate) {
        }

    }

}
