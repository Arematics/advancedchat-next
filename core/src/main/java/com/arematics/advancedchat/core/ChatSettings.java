package com.arematics.advancedchat.core;

import java.util.List;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.api.config.SettingsPage;

/** All settings of the chat itself. The defaults look like vanilla. */
public final class ChatSettings {

    public static final Setting<Integer> VISIBLE_SECONDS = new Setting<>(
            "look.visible_seconds", new SettingType.Number(1, 60, 1), 10
    );
    public static final Setting<Boolean> ALWAYS_VISIBLE = new Setting<>(
            "look.always_visible", new SettingType.Toggle(), false
    );
    public static final Setting<Integer> BACKGROUND = new Setting<>("look.background", new SettingType.Color(), 0);
    public static final Setting<Boolean> INDICATORS = new Setting<>("look.indicators", new SettingType.Toggle(), true);
    public static final Setting<Boolean> HEADS = new Setting<>("look.heads", new SettingType.Toggle(), false);

    /** Off for players who always want the same look. */
    public static final Setting<Boolean> SERVER_THEME = new Setting<>(
            "look.server_theme", new SettingType.Toggle(), true
    );

    public static final Setting<Boolean> TIME_ENABLED = new Setting<>("time.enabled", new SettingType.Toggle(), false);
    public static final Setting<String> TIME_FORMAT = new Setting<>(
            "time.format",
            new SettingType.Choice(List.of("HH:mm", "HH:mm:ss", "[HH:mm]", "[HH:mm:ss]", "hh:mm a")),
            "HH:mm"
    );
    public static final Setting<Integer> TIME_COLOR = new Setting<>("time.color", new SettingType.Color(), 0xAAAAAA);

    public static final Setting<Integer> HISTORY_SIZE = new Setting<>(
            "history.size", new SettingType.Number(100, 10000, 100), 5000
    );
    public static final Setting<Integer> STACK_RANGE = new Setting<>(
            "history.stack_range", new SettingType.Number(0, 20, 1), 0
    );
    public static final Setting<Boolean> CLEAR_ON_LEAVE = new Setting<>(
            "history.clear_on_leave", new SettingType.Toggle(), true
    );

    public static final Setting<Boolean> FIND_SENDER = new Setting<>(
            "players.find_sender", new SettingType.Toggle(), true
    );
    public static final Setting<String> SENDER_PATTERN = new Setting<>(
            "players.pattern", new SettingType.Pattern(256), ""
    );

    public static final Setting<Boolean> HIGHLIGHT_NAME = new Setting<>(
            "players.highlight_name", new SettingType.Toggle(), false
    );
    public static final Setting<Integer> NAME_COLOR = new Setting<>(
            "players.name_color", new SettingType.Color(), 0xFFAA00
    );
    public static final Setting<Boolean> NAME_SOUND = new Setting<>(
            "players.name_sound", new SettingType.Toggle(), false
    );

    public static final Setting<Boolean> SHORTCODES = new Setting<>(
            "input.shortcodes", new SettingType.Toggle(), true
    );
    public static final Setting<Boolean> MENTIONS = new Setting<>("input.mentions", new SettingType.Toggle(), true);
    public static final Setting<Boolean> CALCULATOR = new Setting<>("input.calculator", new SettingType.Toggle(), true);
    /** Off at first, since it would promise colors on servers that do not support them. */
    public static final Setting<Boolean> COLOR_CODES = new Setting<>(
            "input.color_codes", new SettingType.Toggle(), false
    );

    public static final List<SettingsPage> PAGES = List.of(
            new SettingsPage("look", List.of(
                    HEADS, VISIBLE_SECONDS, ALWAYS_VISIBLE, BACKGROUND, INDICATORS, SERVER_THEME
            )),
            new SettingsPage("time", List.of(TIME_ENABLED, TIME_FORMAT, TIME_COLOR)),
            new SettingsPage("players", List.of(
                    HIGHLIGHT_NAME, NAME_COLOR, NAME_SOUND, FIND_SENDER, SENDER_PATTERN
            )),
            new SettingsPage("input", List.of(SHORTCODES, MENTIONS, CALCULATOR, COLOR_CODES)),
            new SettingsPage("history", List.of(HISTORY_SIZE, STACK_RANGE, CLEAR_ON_LEAVE))
    );

    private ChatSettings() {
    }

}
