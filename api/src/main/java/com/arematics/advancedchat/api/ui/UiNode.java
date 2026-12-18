package com.arematics.advancedchat.api.ui;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/**
 * Description of a user interface. Adapters turn it into real widgets, so screens survive a change of the UI library.
 * Ids are unique within one view and are reported back through {@link UiHandler}.
 */
public sealed interface UiNode {

    record Label(@NotNull ChatText text) implements UiNode {

    }

    record Button(@NotNull String id, @NotNull ChatText text) implements UiNode {

    }

    /** @param hint shown while the input is empty */
    record TextInput(@NotNull String id, @NotNull String value, int maxLength, @NotNull String hint) implements UiNode {

    }

    record Toggle(@NotNull String id, @NotNull ChatText text, boolean value) implements UiNode {

    }

    record Choice(@NotNull String id, @NotNull List<String> options, @NotNull String selected) implements UiNode {

        public Choice {
            options = List.copyOf(options);
            if (!options.contains(selected)) throw new IllegalArgumentException("Unknown option: " + selected);
        }

    }

    record Slider(@NotNull String id, int min, int max, int step, int value) implements UiNode {

    }

    record ColorPicker(@NotNull String id, int rgb) implements UiNode {

    }

    /** Takes the full width. Only for screens of the mod itself, a server cannot describe it. */
    record Drawing(int height, @NotNull CanvasPainter painter) implements UiNode {

    }

    /** Gives a node a fixed width, for example a side bar. */
    record Sized(int width, @NotNull UiNode content) implements UiNode {

    }

    /** A place whose content can be replaced later, see {@link UiView#replace}. */
    record Slot(@NotNull String id, @NotNull UiNode content) implements UiNode {

    }

    record Group(@NotNull Direction direction, boolean scrollable, @NotNull List<UiNode> children) implements UiNode {

        public Group {
            children = List.copyOf(children);
        }

    }

    enum Direction {

        ROW,
        COLUMN

    }

}
