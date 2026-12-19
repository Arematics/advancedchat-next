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

/**
 * Values of all settings in several layers. Unknown keys are kept, so nothing is lost while an extension is missing.
 * Not thread-safe: use it from one thread only.
 */
public class Settings {

    private static final List<Layer> STRONGEST_FIRST = List.of(
            Layer.USER_ON_SERVER, Layer.SERVER, Layer.USER
    );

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

    /** @throws IllegalArgumentException if the text is not a valid value */
    public void set(@NotNull Layer layer, @NotNull Setting<?> setting, @NotNull String text) {
        setting.type().parse(text);
        change(layer, setting.key(), text);
    }

    public void reset(@NotNull Layer layer, @NotNull Setting<?> setting) {
        change(layer, setting.key(), null);
    }

    /**
     * The player chooses a value. It only counts for this server if the server has a say in this setting.
     *
     * @throws IllegalArgumentException if the text is not a valid value
     */
    public void choose(@NotNull Setting<?> setting, @NotNull String text) {
        set(chosenLayer(setting), setting, text);
    }

    /** Gives up the own value. */
    public void forget(@NotNull Setting<?> setting) {
        reset(chosenLayer(setting), setting);
    }

    public boolean isChosen(@NotNull Setting<?> setting) {
        return origin(setting) == chosenLayer(setting);
    }

    private Layer chosenLayer(Setting<?> setting) {
        boolean fromServer = parse(setting, layers.get(Layer.SERVER).get(setting.key())) != null;
        return fromServer ? Layer.USER_ON_SERVER : Layer.USER;
    }

    /** @return the key of the setting that has its previous value again, or null if there is nothing to undo */
    public @Nullable String undo() {
        Change change = changes.pollLast();
        if (change == null) return null;

        write(change.layer, change.key, change.previous);
        return change.key;
    }

    public boolean canUndo() {
        return !changes.isEmpty();
    }

    /** Starts a new undo history, for example when the settings screen opens. */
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

        // Dragging a slider reports many values, but is one step for the player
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
            // Edited by hand or written by another version: the next layer decides
            return null;
        }
    }

    private record Change(Layer layer, String key, String previous) {

    }

}
