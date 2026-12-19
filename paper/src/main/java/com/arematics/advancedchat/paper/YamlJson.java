package com.arematics.advancedchat.paper;

import java.util.List;
import java.util.Map;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

/** Turns files into what is sent to the players. */
final class YamlJson {

    /** Settings have dots in their names, which Bukkit would take for a path. */
    private static final char NO_SEPARATOR = '\0';

    private YamlJson() {
    }

    /** @throws IllegalArgumentException if it is not valid YAML */
    static @NotNull JsonObject read(@NotNull String yaml) {
        YamlConfiguration file = new YamlConfiguration();
        file.options().pathSeparator(NO_SEPARATOR);
        try {
            file.loadFromString(yaml);
        } catch (InvalidConfigurationException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        return convert(file).getAsJsonObject();
    }

    private static JsonElement convert(Object value) {
        return switch (value) {
            case ConfigurationSection section -> convert(section.getValues(false));
            case Map<?, ?> map -> {
                JsonObject json = new JsonObject();
                map.forEach((key, entry) -> {
                    if (entry != null) json.add(String.valueOf(key), convert(entry));
                });
                yield json;
            }
            case List<?> list -> {
                JsonArray json = new JsonArray();
                list.forEach(entry -> json.add(convert(entry)));
                yield json;
            }
            case Boolean flag -> new JsonPrimitive(flag);
            case Number number -> new JsonPrimitive(number);
            default -> new JsonPrimitive(String.valueOf(value));
        };
    }

}
