package com.arematics.advancedchat.api.text;

import org.jetbrains.annotations.NotNull;

public record TextSpan(@NotNull String content, @NotNull TextStyle style) {

}
