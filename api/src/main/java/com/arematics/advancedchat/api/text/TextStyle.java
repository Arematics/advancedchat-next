package com.arematics.advancedchat.api.text;

import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @param color  RGB color, or null to inherit the default
 * @param handle click, hover and other data only the platform understands
 */
public record TextStyle(
        @Nullable Integer color,
        boolean bold,
        boolean italic,
        boolean underlined,
        boolean strikethrough,
        boolean obfuscated,
        @Nullable NativeHandle handle
) {

    public static final TextStyle EMPTY = new TextStyle(null, false, false, false, false, false, null);

    public @NotNull TextStyle withColor(@Nullable Integer color) {
        return new TextStyle(color, bold, italic, underlined, strikethrough, obfuscated, handle);
    }

}
