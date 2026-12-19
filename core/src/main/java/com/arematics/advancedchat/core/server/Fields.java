package com.arematics.advancedchat.core.server;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Values of an object written by somebody else. Every mistake is an {@link IllegalArgumentException} with its place. */
final class Fields {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final JsonObject json;

    Fields(@Nullable JsonElement element) {
        if (element == null || !element.isJsonObject()) throw new IllegalArgumentException("Not an object: " + element);
        this.json = element.getAsJsonObject();
    }

    @NotNull String id(@NotNull String key) {
        String id = text(key, 64);
        if (!ID.matcher(id).matches()) throw new IllegalArgumentException("Not a valid " + key + ": " + id);
        return id;
    }

    @NotNull String text(@NotNull String key, int maxLength) {
        String text = text(key, "", maxLength);
        if (text.isEmpty()) throw new IllegalArgumentException(key + " is missing");
        return text;
    }

    @NotNull String text(@NotNull String key, @NotNull String missing, int maxLength) {
        JsonPrimitive value = value(key);
        if (value == null) return missing;

        String text = value.getAsString();
        if (text.length() > maxLength) throw new IllegalArgumentException(key + " is longer than " + maxLength);
        return text;
    }

    /** @return null if it is missing or empty */
    @Nullable String optional(@NotNull String key, int maxLength) {
        String text = text(key, "", maxLength);
        return text.isEmpty() ? null : text;
    }

    boolean flag(@NotNull String key, boolean missing) {
        JsonPrimitive value = value(key);
        return value == null ? missing : value.getAsBoolean();
    }

    /** @return a share between 0 and 1, written as 40 or "40%" */
    double percent(@NotNull String key, double missing) {
        JsonPrimitive value = value(key);
        if (value == null) return missing;

        double percent;
        try {
            percent = Double.parseDouble(value.getAsString().replace("%", "").strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " is not a number: " + value.getAsString(), exception);
        }
        if (!(percent >= 0 && percent <= 100)) throw new IllegalArgumentException(key + " has to be 0 to 100 percent");
        return percent / 100;
    }

    <E extends Enum<E>> @NotNull E choice(@NotNull String key, @NotNull Class<E> type, @NotNull E missing) {
        JsonPrimitive value = value(key);
        if (value == null) return missing;

        String name = value.getAsString();
        return Arrays.stream(type.getEnumConstants())
                .filter(constant -> constant.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(key + " cannot be " + name + ", only "
                                                                + Arrays.toString(type.getEnumConstants()).toLowerCase(Locale.ROOT)));
    }

    /** @return an empty one if it is missing */
    @NotNull JsonObject object(@NotNull String key) {
        JsonElement element = json.get(key);
        return element == null ? new JsonObject() : new Fields(element).json;
    }

    /** @return an empty one if it is missing */
    @NotNull JsonArray array(@NotNull String key, int maxSize) {
        JsonElement element = json.get(key);
        if (element == null) return new JsonArray();
        if (!element.isJsonArray()) throw new IllegalArgumentException(key + " is not a list");
        if (element.getAsJsonArray().size() > maxSize) {
            throw new IllegalArgumentException(key + " has more than " + maxSize + " entries");
        }
        return element.getAsJsonArray();
    }

    private @Nullable JsonPrimitive value(String key) {
        JsonElement element = json.get(key);
        if (element == null) return null;
        if (!element.isJsonPrimitive()) throw new IllegalArgumentException(key + " is not a single value");
        return element.getAsJsonPrimitive();
    }

}
