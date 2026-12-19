package com.arematics.advancedchat.api.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Symbols of the resource packs in use. Filters write them as {@code :item/gui/friend:}. */
@FunctionalInterface
public interface Symbols {

    /** Stands for every symbol in the plain text of a message. */
    char PLACEHOLDER = '\uFFFC';

    /** A name without a folder is no symbol, otherwise ordinary text between two colons could become one. */
    Pattern WRITTEN = Pattern.compile(":((?:[a-z0-9_.-]+:)?(?:[a-z0-9_.-]+/)+([a-z0-9_.-]+)):");

    /** @return the look of the {@link #PLACEHOLDER} that shows this symbol, or null if no resource pack has it */
    @Nullable TextStyle find(@NotNull String name);

    /** Turns written names into the symbols. Unknown ones stay as they are. */
    default @NotNull ChatText show(@NotNull String text, @NotNull TextStyle style) {
        Matcher matcher = WRITTEN.matcher(text);
        List<TextSpan> spans = new ArrayList<>();
        int position = 0;
        while (matcher.find()) {
            TextStyle symbol = find(matcher.group(1));
            if (symbol == null) continue;

            spans.add(new TextSpan(text.substring(position, matcher.start()), style));
            spans.add(new TextSpan(String.valueOf(PLACEHOLDER), symbol));
            position = matcher.end();
        }
        if (position == 0) return ChatText.of(text, style);

        spans.add(new TextSpan(text.substring(position), style));
        return new ChatText(spans.stream().filter(span -> !span.content().isEmpty()).toList());
    }

    /** Keeps only the last part of the names, for texts that should be short. */
    static @NotNull String shorten(@NotNull String text) {
        return WRITTEN.matcher(text).replaceAll("$2");
    }

}
