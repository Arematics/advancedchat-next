package com.arematics.advancedchat.core.filter;

import static java.util.Objects.requireNonNullElse;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
