package com.arematics.advancedchat.api.ui;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/**
 * Description of a user interface. Adapters turn it into real widgets, so screens survive a change of the UI library.
 * Ids are unique within one view and are reported back through {@link UiHandler}.
 */
public sealed interface UiNode {

    /** Text that wraps if there is not enough room. */
    record Label(@NotNull ChatText text) implements UiNode {

    }

    /** Reports a press through {@link UiHandler#onClick}. */
    record Button(@NotNull String id, @NotNull ChatText text, @NotNull Look look) implements UiNode {

        public Button(@NotNull String id, @NotNull ChatText text) {
            this(id, text, Look.NORMAL);
        }

    }

    /**
     * One line of text to type.
     *
     * @param hint    shown while the input is empty
     * @param symbols whether names like {@code :item/gui/friend:} are shown as symbols, the value keeps the names
     */
    record TextInput(
            @NotNull String id,
            @NotNull String value,
            int maxLength,
            @NotNull String hint,
            boolean symbols
    ) implements UiNode {

        public TextInput(@NotNull String id, @NotNull String value, int maxLength, @NotNull String hint) {
            this(id, value, maxLength, hint, false);
        }

    }

    /** A switch, reports "true" or "false". */
    record Toggle(@NotNull String id, @NotNull ChatText text, boolean value) implements UiNode {

    }

    /** One out of several options, reports the chosen one. */
    record Choice(@NotNull String id, @NotNull List<String> options, @NotNull String selected) implements UiNode {

        public Choice {
            options = List.copyOf(options);
            if (!options.contains(selected)) throw new IllegalArgumentException("Unknown option: " + selected);
        }

    }

    /**
     * A choice whose options can be marked as favorites, with a button at its side that adds a new one.
     *
     * @param favorite changes to the name of an option whose star was pressed. An open list keeps its order.
     * @param add      id of the button
     * @param addHint  what the button does
     */
    record Picker(
            @NotNull String id,
            @NotNull List<Option> options,
            @NotNull String selected,
            @NotNull String favorite,
            @NotNull String add,
            @NotNull ChatText addHint
    ) implements UiNode {

        public Picker {
            options = List.copyOf(options);
            if (options.stream().noneMatch(option -> option.name().equals(selected))) {
                throw new IllegalArgumentException("Unknown option: " + selected);
            }
        }

        public @NotNull List<String> names() {
            return options.stream().map(Option::name).toList();
        }

        public record Option(@NotNull String name, boolean favorite) {

        }

    }

    /** Whole numbers from {@code min} to {@code max}. */
    record Slider(@NotNull String id, int min, int max, int step, int value) implements UiNode {

    }

    /** Reports a color as "#RRGGBB". */
    record ColorPicker(@NotNull String id, int rgb) implements UiNode {

    }

    /** Takes the full width. Only for screens of the mod itself, a server cannot describe it. */
    record Drawing(int height, @NotNull CanvasPainter painter) implements UiNode {

    }

    /** Sets one entry of a list apart from the others. */
    record Card(@NotNull UiNode content) implements UiNode {

    }

    /**
     * One line of a list, as flat as its controls.
     *
     * @param content next to each other
     * @param hint    shown to a player who points at it, or empty
     */
    record Entry(@NotNull List<UiNode> content, @NotNull ChatText hint) implements UiNode {

        public Entry {
            content = List.copyOf(content);
        }

    }

    /** Gives a node a fixed width, for example a side bar. */
    record Sized(int width, @NotNull UiNode content) implements UiNode {

    }

    /** A place whose content can be replaced later, see {@link UiView#replace}. */
    record Slot(@NotNull String id, @NotNull UiNode content) implements UiNode {

    }

    /** Several nodes next to or below each other. Everything that can grow shares the free room. */
    record Group(@NotNull Direction direction, boolean scrollable, @NotNull List<UiNode> children) implements UiNode {

        public Group {
            children = List.copyOf(children);
        }

    }

    /** What a button means. The adapter decides how that looks. */
    enum Look {

        NORMAL,
        /** For what most players want to do on this screen. */
        MAIN,
        /** For what cannot be taken back. */
        DANGER,
        /** Hardly visible, for what is rarely needed. */
        QUIET,
        /** Entry of a side bar. Takes the full width. */
        PAGE,
        /** The entry of the side bar that is shown right now. */
        OPEN_PAGE

    }

    enum Direction {

        ROW,
        COLUMN

    }

}
