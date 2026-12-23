package com.arematics.advancedchat.api.message;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record Sender(@Nullable UUID id, @NotNull String name) {

}
