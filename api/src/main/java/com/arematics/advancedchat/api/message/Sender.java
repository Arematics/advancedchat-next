package com.arematics.advancedchat.api.message;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** @param id null if only the name is known, for example of a player on another server of a network */
public record Sender(@Nullable UUID id, @NotNull String name) {

}
