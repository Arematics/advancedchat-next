package com.arematics.advancedchat.core.config;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import com.arematics.advancedchat.api.config.Setting;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Settings {

    private static final List<Layer> STRONGEST_FIRST = List.of(Layer.USER, Layer.SERVER);

    private final Map<Layer, Map<String, String>> layers = new EnumMap<>(Layer.class);
    private final Deque<Change> changes = new ArrayDeque<>();

    public Settings() {
        STRONGEST_FIRST.forEach(layer -> layers.put(layer, new HashMap<>()));
    }

    public <T> @NotNull T get(@NotNull Setting<T> setting) {
        for (Layer layer : STRONGEST_FIRST) {
            T value = parse(setting, layers.get(layer).get(setting.key()));
            if (value != null) return value;
        }
        return setting.defaultValue();
    }

    public <T> @NotNull String getText(@NotNull Setting<T> setting) {
        return setting.type().format(get(setting));
    }

    public @NotNull Layer origin(@NotNull Setting<?> setting) {
        for (Layer layer : STRONGEST_FIRST) {
            if (parse(setting, layers.get(layer).get(setting.key())) != null) return layer;
        }
        return Layer.DEFAULT;
    }

    public void set(@NotNull Layer layer, @NotNull Setting<?> setting, @NotNull String text) {
        setting.type().parse(text);
        change(layer, setting.key(), text);
    }

    public void reset(@NotNull Layer layer, @NotNull Setting<?> setting) {
        change(layer, setting.key(), null);
    }

    public void choose(@NotNull Setting<?> setting, @NotNull String text) {
        set(Layer.USER, setting, text);
    }

    public void forget(@NotNull Setting<?> setting) {
        reset(Layer.USER, setting);
    }

    public boolean isChosen(@NotNull Setting<?> setting) {
        return origin(setting) == Layer.USER;
    }

    public @Nullable String undo() {
        Change change = changes.pollLast();
        if (change == null) return null;

        write(change.layer, change.key, change.previous);
        return change.key;
    }

    public boolean canUndo() {
        return !changes.isEmpty();
    }

    public void forgetChanges() {
        changes.clear();
    }

    public @NotNull Map<String, String> values(@NotNull Layer layer) {
        return new TreeMap<>(layers.get(layer));
    }

    public void load(@NotNull Layer layer, @NotNull Map<String, String> values) {
        Map<String, String> target = layers.get(layer);
        target.clear();
        target.putAll(values);
        changes.clear();
    }

    private void change(Layer layer, String key, String text) {
        String previous = layers.get(layer).get(key);
        if (Objects.equals(previous, text)) return;

        Change last = changes.peekLast();
        if (last == null || last.layer != layer || !last.key.equals(key)) {
            changes.addLast(new Change(layer, key, previous));
        }
        write(layer, key, text);
    }

    private void write(Layer layer, String key, String text) {
        if (text == null) {
            layers.get(layer).remove(key);
            return;
        }
        layers.get(layer).put(key, text);
    }

    private <T> T parse(Setting<T> setting, String text) {
        if (text == null) return null;

        try {
            return setting.type().parse(text);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private record Change(Layer layer, String key, String previous) {

    }

}
