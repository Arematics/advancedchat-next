package com.arematics.advancedchat.core.filter;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What all filters together make of a message.
 *
 * @param applied filters that have found something, in their order
 */
record FilterResult(@NotNull ChatText text, @NotNull List<ChatFilter> applied) {

    boolean isHidden() {
        return applied.stream().anyMatch(filter -> filter.action().replacement() == Replacement.HIDE);
    }

    /** @return RGB color of the last filter that sets one */
    @Nullable Integer background() {
        return applied.reversed().stream()
                .map(filter -> filter.action().background())
                .filter(color -> color != null)
                .findFirst().orElse(null);
    }

}
