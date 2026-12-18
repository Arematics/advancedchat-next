package com.arematics.advancedchat.api.message;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

public record Sender(@NotNull UUID id, @NotNull String name) {

}
