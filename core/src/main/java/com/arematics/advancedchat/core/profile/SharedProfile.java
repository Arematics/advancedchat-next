package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.WindowState;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class SharedProfile {

    static final int MAX_LENGTH = 500_000;

    private static final String TYPE = "advancedchat-profile";
    private static final int MAX_TABS = 100;
    private static final int MAX_WINDOWS = 50;
    private static final int MAX_FILTERS = 500;
    private static final int MAX_TEXT = 1000;
    private static final Gson GSON = new Gson();

    private SharedProfile() {
    }

    static @NotNull String write(@NotNull Profile profile, @NotNull String name) {
        Profile shared = profile.copy(name);
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE);
        json.addProperty("name", name);
        json.add("settings", GSON.toJsonTree(shared.settings()));
        json.add("tabs", GSON.toJsonTree(shared.layout().tabs()));
        json.add("windows", GSON.toJsonTree(shared.layout().windows()));
        json.add("filters", GSON.toJsonTree(shared.filters()));
        return GSON.toJson(json);
    }

    /**
     * Reads what somebody else has shared. What this version does not understand is left out.
     *
     * @param unnamed the name of the profile if it has none
     * @throws IllegalArgumentException if the text is not a shared profile
     */
    static @NotNull Profile read(@NotNull String text, @NotNull String unnamed) {
        if (text.length() > MAX_LENGTH) throw new IllegalArgumentException("Too long");
        try {
            JsonObject json = JsonParser.parseString(withoutMark(text)).getAsJsonObject();
            if (!TYPE.equals(json.get("type").getAsString())) throw new IllegalArgumentException("Another type");

            List<ChatTab> tabs = each(json, "tabs", MAX_TABS, SharedProfile::tab);
            List<WindowState> windows = each(json, "windows", MAX_WINDOWS, SharedProfile::window);
            Layout layout = tabs.isEmpty() ? Profile.emptyLayout() : new Layout(tabs, windows);
            return Profile.create(name(json, unnamed))
                    .withSettings(settings(json))
                    .withLayout(layout)
                    .withFilters(filters(json));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Not a profile", exception);
        }
    }

    /** Some editors begin a file with an invisible mark. */
    private static String withoutMark(String text) {
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    private static String name(JsonObject json, String unnamed) {
        if (!json.has("name")) return unnamed;

        String name = json.get("name").getAsString().replaceAll("§.?|\\p{Cntrl}", "").strip();
        if (name.isEmpty()) return unnamed;
        return name.substring(0, Math.min(name.length(), Profile.MAX_NAME)).strip();
    }

    private static Map<String, String> settings(JsonObject json) {
        if (!json.has("settings")) return Map.of();

        JsonObject given = json.getAsJsonObject("settings");
        Map<String, String> settings = new HashMap<>();
        ChatSettings.PAGES.stream().flatMap(page -> page.settings().stream()).forEach(setting -> {
            String value = value(given.get(setting.key()), setting);
            if (value != null) settings.put(setting.key(), value);
        });
        return settings;
    }

    private static @Nullable String value(@Nullable JsonElement given, Setting<?> setting) {
        if (given == null) return null;
        try {
            String value = given.getAsString();
            setting.type().parse(value);
            return value;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static List<ChatFilter> filters(JsonObject json) {
        Set<String> ids = new HashSet<>();
        return each(json, "filters", MAX_FILTERS, SharedProfile::filter).stream()
                .map(filter -> ids.add(filter.id()) ? filter : filter.copy())
                .toList();
    }

    private static <T> List<T> each(JsonObject json, String key, int max, Function<JsonObject, T> reader) {
        if (!json.has(key)) return List.of();

        JsonArray given = json.getAsJsonArray(key);
        if (given.size() > max) throw new IllegalArgumentException("Too many " + key);

        List<T> readable = new ArrayList<>();
        for (JsonElement element : given) {
            try {
                readable.add(reader.apply(element.getAsJsonObject()));
            } catch (RuntimeException exception) {
                continue;
            }
        }
        return readable;
    }

    private static ChatTab tab(JsonObject json) {
        ChatTab tab = GSON.fromJson(json, ChatTab.class);
        checkKnown(json, "match", tab.match());
        checkLength(tab.name());
        checkLength(tab.text());
        checkLength(tab.startInput());
        return tab;
    }

    private static WindowState window(JsonObject json) {
        WindowState window = GSON.fromJson(json, WindowState.class);
        Objects.requireNonNull(window.active());
        return window;
    }

    private static ChatFilter filter(JsonObject json) {
        ChatFilter filter = GSON.fromJson(json, ChatFilter.class);
        checkKnown(json, filter);
        return filter;
    }

    private static void checkKnown(JsonObject json, ChatFilter filter) {
        JsonObject condition = json.getAsJsonObject("condition");
        checkKnown(condition, "match", filter.condition().match());
        checkKnown(condition, "source", filter.condition().source());
        checkLength(filter.name());
        checkLength(filter.condition().text());
        if (json.has("action")) {
            JsonObject action = json.getAsJsonObject("action");
            checkKnown(action, "replacement", filter.action().replacement());
            checkKnown(action, "notice", filter.action().notice());
            checkLength(filter.action().text());
        }
        for (int index = 0; index < filter.children().size(); index++) {
            checkKnown(json.getAsJsonArray("children").get(index).getAsJsonObject(), filter.children().get(index));
        }
    }

    /** An unknown value would become another one, and a filter could then hide everything. */
    private static void checkKnown(JsonObject json, String key, Enum<?> read) {
        if (json.has(key) && !json.get(key).getAsString().equals(read.name())) {
            throw new IllegalArgumentException("Unknown " + key);
        }
    }

    private static void checkLength(String text) {
        if (text.length() > MAX_TEXT) throw new IllegalArgumentException("A text is too long");
    }

}
