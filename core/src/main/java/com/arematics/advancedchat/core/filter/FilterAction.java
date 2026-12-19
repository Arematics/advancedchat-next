package com.arematics.advancedchat.core.filter;

import static java.util.Objects.requireNonNullElse;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a filter does with a message. Values missing in a file become the defaults.
 *
 * @param text         new text, see {@link ReplacementText}; only used by some replacements
 * @param color        RGB color of the text, or null to keep it
 * @param colorMessage whether the color applies to the whole message instead of the found text
 * @param background   RGB color behind the message, or null for none
 * @param sound        id such as "block.note_block.bell", or empty for none
 */
public record FilterAction(
        @NotNull Replacement replacement,
        @NotNull String text,
        @Nullable Integer color,
        boolean colorMessage,
        @Nullable Integer background,
        @NotNull Notice notice,
        @NotNull String sound,
        boolean narrate
) {

    public static final FilterAction NOTHING =
            new FilterAction(Replacement.KEEP, "", null, false, null, Notice.NONE, "", false);

    public FilterAction {
        replacement = requireNonNullElse(replacement, Replacement.KEEP);
        text = requireNonNullElse(text, "");
        notice = requireNonNullElse(notice, Notice.NONE);
        sound = requireNonNullElse(sound, "");
    }

}
