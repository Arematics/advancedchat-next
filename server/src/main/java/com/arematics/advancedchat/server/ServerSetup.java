package com.arematics.advancedchat.server;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Everything from the files, checked.
 *
 * @param configs ready to send, by their ids
 */
public record ServerSetup(@NotNull List<Rule> rules, @NotNull Map<String, JsonObject> configs) {

    static final ServerSetup EMPTY = new ServerSetup(List.of(), Map.of());

    /** @return id of the first configuration that is meant for somebody with these permissions */
    @Nullable String choose(@NotNull Predicate<String> hasPermission) {
        return rules.stream()
                .filter(rule -> rule.permission().isEmpty() || hasPermission.test(rule.permission()))
                .map(Rule::id)
                .filter(configs::containsKey)
                .findFirst().orElse(null);
    }

    /** @param permission empty for everybody */
    public record Rule(@NotNull String id, @NotNull String permission) {

    }

}
