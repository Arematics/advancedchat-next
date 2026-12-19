package com.arematics.advancedchat.api.text;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;

/** Immutable styled text, independent of the text classes of any Minecraft version. */
public record ChatText(@NotNull List<TextSpan> spans) {

    public static final ChatText EMPTY = new ChatText(List.of());

    public ChatText {
        spans = List.copyOf(spans);
    }

    public static @NotNull ChatText of(@NotNull String content) {
        return of(content, TextStyle.EMPTY);
    }

    public static @NotNull ChatText of(@NotNull String content, @NotNull TextStyle style) {
        return content.isEmpty() ? EMPTY : new ChatText(List.of(new TextSpan(content, style)));
    }

    public @NotNull String plain() {
        return spans.stream().map(TextSpan::content).collect(Collectors.joining());
    }

    /** The styled part between two positions of {@link #plain()}. */
    public @NotNull ChatText slice(int start, int end) {
        List<TextSpan> part = new ArrayList<>();
        int position = 0;
        for (TextSpan span : spans) {
            int length = span.content().length();
            int from = Math.max(0, start - position);
            int to = Math.min(length, end - position);
            if (from < to) part.add(new TextSpan(span.content().substring(from, to), span.style()));
            position += length;
        }
        return new ChatText(part);
    }

    public @NotNull ChatText append(@NotNull ChatText other) {
        List<TextSpan> joined = new ArrayList<>(spans);
        joined.addAll(other.spans);
        return new ChatText(joined);
    }

}
