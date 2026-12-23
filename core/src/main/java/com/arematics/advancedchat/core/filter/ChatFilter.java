package com.arematics.advancedchat.core.filter;

import static java.util.Objects.requireNonNull;
import static java.util.Objects.requireNonNullElse;

import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

public record ChatFilter(
        @NotNull String id,
        @NotNull String name,
        boolean enabled,
        @NotNull FilterCondition condition,
        @NotNull FilterAction action,
        @NotNull List<ChatFilter> children
) {

    public ChatFilter {
        requireNonNull(id);
        requireNonNull(condition);
        name = requireNonNullElse(name, "");
        action = requireNonNullElse(action, FilterAction.NOTHING);
        children = children == null ? List.of() : List.copyOf(children);
    }

    public static @NotNull ChatFilter create(@NotNull String name, @NotNull String text) {
        FilterCondition condition = new FilterCondition(
                FilterMatch.CONTAINS, text, false, FilterSource.ANYONE, "", ""
        );
        return new ChatFilter(newId(), name, true, condition, FilterAction.NOTHING, List.of());
    }

    public @NotNull ChatFilter withEnabled(boolean enabled) {
        return new ChatFilter(id, name, enabled, condition, action, children);
    }

    public @NotNull ChatFilter copy() {
        return new ChatFilter(
                newId(), name, enabled, condition, action, children.stream().map(ChatFilter::copy).toList()
        );
    }

    @NotNull ChatFilter anywhere() {
        return new ChatFilter(
                id, name, enabled, condition.anywhere(), action, children.stream().map(ChatFilter::anywhere).toList()
        );
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }

}
