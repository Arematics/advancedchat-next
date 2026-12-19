package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Filters that work one after another, each on the result of the one before. */
class FilterRun {

    private final List<CompiledFilter> filters;

    FilterRun(@NotNull List<ChatFilter> filters) {
        this.filters = filters.stream().map(CompiledFilter::new).toList();
    }

    @NotNull FilterResult apply(@NotNull ChatMessage message, @NotNull String server) {
        List<ChatFilter> applied = new ArrayList<>();
        ChatText text = apply(message.display(), message, server, applied);
        return new FilterResult(text, List.copyOf(applied));
    }

    @NotNull ChatText apply(
            @NotNull ChatText text,
            @NotNull ChatMessage message,
            @NotNull String server,
            @NotNull List<ChatFilter> applied
    ) {
        ChatText current = text;
        for (CompiledFilter filter : filters) {
            current = filter.apply(current, message, server, applied);
        }
        return current;
    }

    @Nullable FilterProblem problem(@NotNull String id) {
        return filters.stream()
                .map(filter -> filter.problem(id))
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
    }

}
