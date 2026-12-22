package com.arematics.advancedchat.core.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import org.jetbrains.annotations.NotNull;

/** Rows with a name, an explanation and a control. All texts come from the language files below one prefix. */
public class Form {

    public static final TextStyle DESCRIPTION = TextStyle.EMPTY.withColor(Palette.MUTED_TEXT & 0xFFFFFF);
    public static final TextStyle WARNING = TextStyle.EMPTY.withColor(Palette.DANGER & 0xFFFFFF);
    public static final UiNode NOTHING = new UiNode.Group(Direction.COLUMN, false, List.of());

    private final String prefix;
    private final Translator translator;

    /** @param prefix for example "advancedchat.tab" */
    public Form(@NotNull String prefix, @NotNull Translator translator) {
        this.prefix = prefix;
        this.translator = translator;
    }

    public @NotNull String text(@NotNull String key, @NotNull Object... arguments) {
        return translator.translate(prefix + "." + key, arguments);
    }

    /** Needs the texts {@code key} and {@code key.description}. */
    public @NotNull UiNode row(@NotNull String key, @NotNull UiNode control) {
        return entry(ChatText.of(text(key)), text(key + ".description"), control);
    }

    /** @param hint explains it to a player who points at it, or empty */
    public static @NotNull UiNode entry(@NotNull ChatText name, @NotNull String hint, @NotNull UiNode... controls) {
        List<UiNode> nodes = new ArrayList<>(List.of(new UiNode.Label(name)));
        nodes.addAll(List.of(controls));
        return new UiNode.Entry(nodes, ChatText.of(hint));
    }

    public @NotNull UiNode toggle(@NotNull String id, boolean value) {
        return row(id, new UiNode.Toggle(id, ChatText.EMPTY, value));
    }

    /** Offers all values of an enum. Their names are the texts {@code id.value}. */
    public <E extends Enum<E>> @NotNull UiNode choice(@NotNull String id, @NotNull E selected) {
        List<String> names = Arrays.stream(selected.getDeclaringClass().getEnumConstants())
                .map(value -> name(id, value))
                .toList();
        return row(id, new UiNode.Choice(id, names, name(id, selected)));
    }

    /** @param name as offered by {@link #choice} */
    public <E extends Enum<E>> @NotNull E chosen(@NotNull String id, @NotNull Class<E> type, @NotNull String name) {
        return Arrays.stream(type.getEnumConstants())
                .filter(value -> name(id, value).equals(name))
                .findFirst().orElseThrow();
    }

    public @NotNull String name(@NotNull String id, @NotNull Enum<?> value) {
        return text(id + "." + value.name().toLowerCase(Locale.ROOT));
    }

}
