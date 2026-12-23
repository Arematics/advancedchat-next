package com.arematics.advancedchat.server;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record ServerSetup(@NotNull List<Rule> rules, @NotNull Map<String, JsonObject> configs) {

    static final ServerSetup EMPTY = new ServerSetup(List.of(), Map.of());

    @Nullable String choose(@NotNull Predicate<String> hasPermission) {
        return rules.stream()
                .filter(rule -> rule.permission().isEmpty() || hasPermission.test(rule.permission()))
                .map(Rule::id)
                .filter(configs::containsKey)
                .findFirst().orElse(null);
    }

    public record Rule(@NotNull String id, @NotNull String permission) {

    }

}
