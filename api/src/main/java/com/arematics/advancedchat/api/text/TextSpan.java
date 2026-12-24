package com.arematics.advancedchat.api.text;

import org.jetbrains.annotations.NotNull;

/** A piece of a {@link ChatText} in which everything has the same style. */
public record TextSpan(@NotNull String content, @NotNull TextStyle style) {

}
