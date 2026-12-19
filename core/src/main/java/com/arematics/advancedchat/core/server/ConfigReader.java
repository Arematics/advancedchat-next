package com.arematics.advancedchat.core.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterMatch;
import com.arematics.advancedchat.core.filter.FilterSource;
import com.arematics.advancedchat.core.filter.Notice;
import com.arematics.advancedchat.core.filter.Replacement;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

/** Reads a {@link ServerConfig}. The plugin uses it as well, so mistakes are found before a player gets them. */
public final class ConfigReader {

    private static final int MAX_TABS = 20;
    private static final int MAX_WINDOWS = 5;
    private static final int MAX_FILTERS = 100;
    private static final double DEFAULT_WIDTH = 0.4;
    private static final double DEFAULT_HEIGHT = 0.3;
    private static final int MAX_DESCRIPTION = 500;
    private static final int MAX_TEXT = 256;
    private static final int MAX_FILTER_TEXT = 1000;
    private static final int MAX_LOGO = Picture.MAX_BYTES * 4 / 3 + 4;

    private static final SettingType.Color COLOR = new SettingType.Color();

    private final List<String> unknownSettings = new ArrayList<>();
    private int filterCount;

    /** @throws IllegalArgumentException if something is missing or wrong */
    public @NotNull ServerConfig read(@NotNull JsonObject json) {
        Fields fields = new Fields(json);
        String id = fields.id("id");
        String prefix = ServerConfig.ID_PREFIX + id + ":";
        List<ChatFilter> filters = filters(fields.array("filters", MAX_FILTERS), prefix);
        List<ChatTab> tabs = tabs(fields.array("tabs", MAX_TABS), prefix, filters);
        return new ServerConfig(
                id, fields.text("revision", MAX_TEXT), fields.text("name", MAX_TEXT),
                fields.text("description", "", MAX_DESCRIPTION),
                theme(new Fields(fields.object("theme"))), settings(fields.object("settings")),
                tabs, windows(fields.array("windows", MAX_WINDOWS), prefix, tabs), filters
        );
    }

    /** @return keys that were left out, because this version does not know them or their value is wrong */
    public @NotNull List<String> unknownSettings() {
        return List.copyOf(unknownSettings);
    }

    private ServerTheme theme(Fields theme) {
        return new ServerTheme(
                theme.optional("accent", 7), theme.optional("background", 7), theme.optional("border", 7),
                theme.optional("logo", MAX_LOGO)
        );
    }

    private Map<String, String> settings(JsonObject json) {
        Map<String, Setting<?>> known = new LinkedHashMap<>();
        ChatSettings.PAGES.forEach(page -> page.settings().forEach(setting -> known.put(setting.key(), setting)));

        Map<String, String> values = new LinkedHashMap<>();
        json.entrySet().forEach(entry -> {
            try {
                String value = entry.getValue().getAsString();
                known.get(entry.getKey()).type().parse(value);
                values.put(entry.getKey(), value);
            } catch (RuntimeException exception) {
                // A server may be newer than the mod, the rest is still useful
                unknownSettings.add(entry.getKey());
            }
        });
        return values;
    }

    private List<ChatTab> tabs(JsonArray json, String prefix, List<ChatFilter> filters) {
        Set<String> ids = new HashSet<>();
        List<ChatTab> tabs = new ArrayList<>();
        for (JsonElement element : json) {
            Fields tab = new Fields(element);
            String id = tab.id("id");
            if (!ids.add(id)) throw new IllegalArgumentException("Two tabs have the id " + id);
            tabs.add(new ChatTab(
                    prefix + id, tab.text("name", MAX_TEXT),
                    tab.choice("match", TabMatch.class, TabMatch.ALL), tab.text("text", "", MAX_TEXT),
                    tab.text("startInput", "", MAX_TEXT), tab.flag("exclusive", false),
                    filterIds(tab.array("filters", MAX_FILTERS), filters)
            ));
        }
        return tabs;
    }

    private List<ServerWindow> windows(JsonArray json, String prefix, List<ChatTab> tabs) {
        Set<String> free = new HashSet<>();
        tabs.forEach(tab -> free.add(tab.id()));
        List<ServerWindow> windows = new ArrayList<>();
        for (JsonElement element : json) {
            Fields window = new Fields(element);
            List<String> ids = new ArrayList<>();
            for (JsonElement tab : window.array("tabs", MAX_TABS)) {
                String name = tab.getAsString();
                String id = prefix + name;
                if (!free.remove(id)) {
                    throw new IllegalArgumentException("There is no tab " + name + ", or it has a window already");
                }
                ids.add(id);
            }
            boolean secondMain = ids.isEmpty() && windows.stream().anyMatch(ServerWindow::isMain);
            if (secondMain) throw new IllegalArgumentException("Only one window can have no tabs, it is the main one");
            windows.add(new ServerWindow(ids, Placement.ofShares(
                    window.percent("x", ids.isEmpty() ? 0 : 1), window.percent("y", 1),
                    window.percent("width", DEFAULT_WIDTH), window.percent("height", DEFAULT_HEIGHT)
            )));
        }
        return windows;
    }

    /** Servers refer to filters by their names. */
    private List<String> filterIds(JsonArray names, List<ChatFilter> filters) {
        List<String> ids = new ArrayList<>();
        for (JsonElement element : names) {
            String name = element.getAsString();
            ids.add(filters.stream()
                            .filter(filter -> filter.name().equals(name))
                            .map(ChatFilter::id)
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("There is no filter named " + name)));
        }
        return ids;
    }

    private List<ChatFilter> filters(JsonArray json, String prefix) {
        Set<String> names = new HashSet<>();
        List<ChatFilter> filters = new ArrayList<>();
        for (int index = 0; index < json.size(); index++) {
            JsonElement filter = json.get(index).deepCopy();
            String name = new Fields(filter).text("name", "", MAX_TEXT);
            // A name stays the same when the server inserts another filter, so tabs do not lose theirs
            complete(filter, prefix + (name.isEmpty() || !names.add(name) ? "#" + index : name));
            filters.add(new Gson().fromJson(filter, ChatFilter.class));
        }
        return filters;
    }

    /** Servers do not write ids, and colors look the same everywhere. */
    private JsonObject complete(JsonElement element, String id) {
        if (++filterCount > MAX_FILTERS) throw new IllegalArgumentException("More than " + MAX_FILTERS + " filters");

        Fields fields = new Fields(element);
        JsonObject filter = element.getAsJsonObject();
        filter.addProperty("id", id);
        filter.addProperty("name", fields.text("name", "", MAX_TEXT));
        filter.addProperty("enabled", true);

        JsonObject condition = fields.object("condition");
        limit(condition, "text", MAX_FILTER_TEXT);
        limit(condition, "sender", MAX_TEXT);
        limit(condition, "server", MAX_TEXT);
        upperCase(condition, "match", FilterMatch.class);
        upperCase(condition, "source", FilterSource.class);
        filter.add("condition", condition);

        JsonObject action = fields.object("action");
        limit(action, "text", MAX_FILTER_TEXT);
        limit(action, "sound", MAX_TEXT);
        upperCase(action, "replacement", Replacement.class);
        upperCase(action, "notice", Notice.class);
        color(action, "color");
        color(action, "background");
        filter.add("action", action);

        JsonArray children = new JsonArray();
        JsonArray given = fields.array("children", MAX_FILTERS);
        for (int index = 0; index < given.size(); index++) {
            children.add(complete(given.get(index), id + "." + index));
        }
        filter.add("children", children);
        return filter;
    }

    private void limit(JsonObject json, String key, int maxLength) {
        if (json.has(key)) json.addProperty(key, new Fields(json).text(key, "", maxLength));
    }

    private <E extends Enum<E>> void upperCase(JsonObject json, String key, Class<E> type) {
        E missing = type.getEnumConstants()[0];
        if (json.has(key)) json.addProperty(key, new Fields(json).choice(key, type, missing).name());
    }

    private void color(JsonObject json, String key) {
        if (json.has(key)) json.addProperty(key, COLOR.parse(json.get(key).getAsString()));
    }

}
