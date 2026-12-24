package com.arematics.advancedchat.ui;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The font of the game. Unlike {@code TextMeasurer} it knows whole texts, whose spans may share a pixel. */
public interface TextFont {

    int width(@NotNull ChatText text);

    int lineHeight();

    /** Breaks a text into lines that are not wider than the given width. */
    @NotNull List<ChatText> wrap(@NotNull ChatText text, int width);

    /** @return as much from the start of the text as fits into the width */
    @NotNull String cut(@NotNull String text, int width);

    /** @return style of what is shown at this distance from the start of a line, or null if nothing is there */
    @Nullable TextStyle styleAt(@NotNull ChatText line, int x);

}
