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

    record TextInput(@NotNull String id, @NotNull String value, int maxLength) implements UiNode {

    }

    record Toggle(@NotNull String id, @NotNull ChatText text, boolean value) implements UiNode {

    }

    record Choice(@NotNull String id, @NotNull List<String> options, @NotNull String selected) implements UiNode {

        public Choice {
            options = List.copyOf(options);
            if (!options.contains(selected)) throw new IllegalArgumentException("Unknown option: " + selected);
        }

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
