package com.arematics.advancedchat.server;

import java.util.List;
import java.util.Map;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.NotNull;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/** Turns files into what is sent to the players. */
final class YamlJson {

    private YamlJson() {
    }

    /** @throws IllegalArgumentException if it is not valid YAML */
    static @NotNull JsonObject read(@NotNull String yaml) {
        Object content;
        try {
            // Only plain values, a file must not be able to create other objects
            content = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
        } catch (YAMLException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        if (content == null) return new JsonObject();
        if (!(content instanceof Map<?, ?>)) throw new IllegalArgumentException("Names with values expected");
        return convert(content).getAsJsonObject();
    }

    private static JsonElement convert(Object value) {
        return switch (value) {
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
