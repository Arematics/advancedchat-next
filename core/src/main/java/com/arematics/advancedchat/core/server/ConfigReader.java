package com.arematics.advancedchat.core.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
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
import org.jetbrains.annotations.Nullable;

/**
 * Reads a {@link ServerConfig}. A server can be newer than the mod, so a single part that is not understood is left out
 * and the rest still works. The plugin uses it as well and refuses such files, so mistakes are found before a player gets
 * them.
 */
public final class ConfigReader {

    private static final int MAX_TABS = 20;
    private static final int MAX_WINDOWS = 5;
    private static final int MAX_FILTERS = 100;
    private static final double DEFAULT_WIDTH = 0.4;
    private static final double DEFAULT_HEIGHT = 0.3;
    private static final int MAX_DESCRIPTION = 500;
    private static final int MAX_TEXT = 256;
    private static final int MAX_EXAMPLES = 20;
    private static final int MAX_FILTER_TEXT = 1000;
    private static final int MAX_LOGO = Picture.MAX_BYTES * 4 / 3 + 4;

    private static final SettingType.Color COLOR = new SettingType.Color();

    private final List<String> unknownSettings = new ArrayList<>();
    private final List<String> leftOut = new ArrayList<>();
    private int filterCount;

    /** @throws IllegalArgumentException if nothing of it can be used */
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
                tabs, windows(fields.array("windows", MAX_WINDOWS), prefix, tabs), filters,
                examples(fields)
        );
    }

    /** @return keys that were left out, because this version does not know them or their value is wrong */
    public @NotNull List<String> unknownSettings() {
        return List.copyOf(unknownSettings);
    }

    /** @return why tabs, windows, filters or parts of the theme were left out */
    public @NotNull List<String> leftOut() {
        return List.copyOf(leftOut);
    }

    /** @return null if this part cannot be used */
    private <T> @Nullable T readPart(Supplier<T> part) {
        try {
            return part.get();
        } catch (RuntimeException exception) {
            leftOut.add(String.valueOf(exception.getMessage()));
            return null;
        }
    }

    /** They only decorate a preview, so a mistake never costs the setup. */
    private List<String> examples(Fields fields) {
        List<String> examples = readPart(() -> readEach(fields.array("examples", MAX_EXAMPLES), text -> {
            if (text.length() <= MAX_TEXT) return text;
            throw new IllegalArgumentException("An example is longer than " + MAX_TEXT);
        }));
        return examples == null ? List.of() : examples;
    }

    private ServerTheme theme(Fields theme) {
        return new ServerTheme(
                themeColor(theme, "accent"), themeColor(theme, "background"), themeColor(theme, "border"),
                readPart(() -> {
                    String logo = theme.optional("logo", MAX_LOGO);
                    return new ServerTheme(null, null, null, logo).logo();
                })
        );
    }

    private @Nullable String themeColor(Fields theme, String key) {
        return readPart(() -> {
            String color = theme.optional(key, MAX_TEXT);
            if (color != null) COLOR.parse(color);
            return color;
        });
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
            ChatTab tab = readPart(() -> tab(new Fields(element), prefix, filters, ids));
            if (tab != null) tabs.add(tab);
        }
        return tabs;
    }

    private ChatTab tab(Fields tab, String prefix, List<ChatFilter> filters, Set<String> ids) {
        String id = tab.id("id");
        if (!ids.add(id)) throw new IllegalArgumentException("Two tabs have the id " + id);
        return new ChatTab(
                prefix + id, tab.text("name", MAX_TEXT),
                tab.choice("match", TabMatch.class, TabMatch.ALL), tab.text("text", "", MAX_TEXT),
                tab.text("startInput", "", MAX_TEXT), tab.flag("exclusive", false),
                filterIds(tab.array("filters", MAX_FILTERS), filters)
        );
    }

    private List<ServerWindow> windows(JsonArray json, String prefix, List<ChatTab> tabs) {
        Set<String> free = new HashSet<>();
        tabs.forEach(tab -> free.add(tab.id()));
        List<ServerWindow> windows = new ArrayList<>();
        for (JsonElement element : json) {
            ServerWindow window = readPart(() -> window(new Fields(element), prefix, free, windows));
            if (window != null) windows.add(window);
        }
        return windows;
    }

    private ServerWindow window(Fields window, String prefix, Set<String> free, List<ServerWindow> others) {
        JsonArray names = window.array("tabs", MAX_TABS);
        boolean isMain = names.isEmpty();
        if (isMain && others.stream().anyMatch(ServerWindow::isMain)) {
            throw new IllegalArgumentException("Only one window can have no tabs, it is the main one");
        }
        Placement placement = Placement.ofShares(
                window.percent("x", isMain ? 0 : 1), window.percent("y", 1),
                window.percent("width", DEFAULT_WIDTH), window.percent("height", DEFAULT_HEIGHT)
        );
        List<String> ids = readEach(names, name -> {
            String id = prefix + name;
            if (free.remove(id)) return id;
            throw new IllegalArgumentException("There is no tab " + name + ", or it has a window already");
        });
        if (!isMain && ids.isEmpty()) throw new IllegalArgumentException("A window has none of its tabs");
        return new ServerWindow(ids, placement);
    }

    /** @return the values of all names that can be used */
    private List<String> readEach(JsonArray names, UnaryOperator<String> reader) {
        List<String> values = new ArrayList<>();
        for (JsonElement name : names) {
            String value = readPart(() -> reader.apply(name.getAsString()));
            if (value != null) values.add(value);
        }
        return values;
    }

    /** Servers refer to filters by their names. */
    private List<String> filterIds(JsonArray names, List<ChatFilter> filters) {
        List<String> ids = readEach(names, name -> filters.stream()
                .filter(filter -> filter.name().equals(name))
                .map(ChatFilter::id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("There is no filter named " + name)));
        if (ids.isEmpty() && !names.isEmpty()) throw new IllegalArgumentException("A tab has none of its filters");
        return ids;
    }

    private List<ChatFilter> filters(JsonArray json, String prefix) {
        Set<String> names = new HashSet<>();
        List<ChatFilter> filters = new ArrayList<>();
        for (int index = 0; index < json.size(); index++) {
            JsonElement given = json.get(index).deepCopy();
            String place = prefix + "#" + index;
            ChatFilter filter = readPart(() -> {
                String name = new Fields(given).text("name", "", MAX_TEXT);
                // A name stays the same when the server inserts another filter, so tabs do not lose theirs
                complete(given, name.isEmpty() || !names.add(name) ? place : prefix + name);
                return new Gson().fromJson(given, ChatFilter.class);
            });
            if (filter != null) filters.add(filter);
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
            JsonElement child = given.get(index);
            String childId = id + "." + index;
            JsonObject completed = readPart(() -> complete(child, childId));
            if (completed != null) children.add(completed);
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
