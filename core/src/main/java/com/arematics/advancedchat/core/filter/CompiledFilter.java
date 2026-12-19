package com.arematics.advancedchat.core.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.core.PatternSearch;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A filter ready for use. */
class CompiledFilter {

    private final ChatFilter filter;
    private final @Nullable PatternSearch search;
    private final boolean invalid;
    private final FilterRun children;

    CompiledFilter(@NotNull ChatFilter filter) {
        this.filter = filter;
        this.children = new FilterRun(filter.children());

        PatternSearch created = null;
        boolean mistake = false;
        try {
            created = createSearch(filter.condition());
        } catch (PatternSyntaxException | StackOverflowError exception) {
            mistake = true;
        }
        this.search = created;
        this.invalid = mistake;
    }

    @Nullable FilterProblem problem() {
        if (invalid) return FilterProblem.INVALID;
        return search != null && search.isTooSlow() ? FilterProblem.TOO_SLOW : null;
    }

    /** @return problem of this filter or of one below it with this id */
    @Nullable FilterProblem problem(@NotNull String id) {
        return filter.id().equals(id) ? problem() : children.problem(id);
    }

    boolean matches(@NotNull ChatMessage message, @NotNull String server) {
        // A filter may look for what another one has made of the message
        return search != null
               && filter.condition().acceptsOrigin(message, server)
               && (search.matches(message.original()) || search.matches(message.display()));
    }

    @NotNull ChatFilter filter() {
        return filter;
    }

    /** @param applied gets this filter and its children if they have found something */
    @NotNull ChatText apply(
            @NotNull ChatText text,
            @NotNull ChatMessage message,
            @NotNull String server,
            @NotNull List<ChatFilter> applied
    ) {
        if (search == null || !filter.enabled() || !filter.condition().acceptsOrigin(message, server)) return text;

        List<MatchResult> matches = search.findAll(text);
        if (matches.isEmpty()) return text;

        applied.add(filter);
        return change(text, matches, part -> children.apply(part, message, server, applied));
    }

    private ChatText change(ChatText text, List<MatchResult> matches, PartChange childChange) {
        FilterAction action = filter.action();
        ChatText colored = action.color() == null ? text : TextEffects.colored(text, action.color());
        if (action.replacement() == Replacement.WHOLE_MESSAGE) {
            ChatText written = childChange.apply(ReplacementText.write(action.text(), colored, matches.getFirst()));
            return isTooLong(written.plain().length(), text) ? text : written;
        }

        ChatText rest = action.colorMessage() ? colored : text;
        List<TextSpan> spans = new ArrayList<>();
        int position = 0;
        int length = 0;
        for (MatchResult match : matches) {
            ChatText replaced = childChange.apply(replace(colored, match));
            length += replaced.plain().length();
            if (isTooLong(length, text)) return text;

            spans.addAll(rest.slice(position, match.start()).spans());
            spans.addAll(replaced.spans());
            position = match.end();
        }
        spans.addAll(rest.slice(position, Integer.MAX_VALUE).spans());
        return new ChatText(spans);
    }

    /** Long messages of the server itself stay usable. */
    private static boolean isTooLong(int length, ChatText before) {
        return length > ReplacementText.MAX_LENGTH && length > before.plain().length();
    }

    private ChatText replace(ChatText text, MatchResult match) {
        ChatText found = text.slice(match.start(), match.end());
        return switch (filter.action().replacement()) {
            case KEEP, HIDE, WHOLE_MESSAGE -> found;
            case FOUND_TEXT -> ReplacementText.write(filter.action().text(), text, match);
            case RAINBOW -> TextEffects.rainbow(found);
            case BACKWARDS -> TextEffects.backwards(found);
            case ROMAN -> TextEffects.roman(found);
            case OWO -> TextEffects.owo(found);
        };
    }

    /** @return null for an unfinished filter, it would otherwise find everything */
    private static PatternSearch createSearch(FilterCondition condition) {
        if (condition.match() == FilterMatch.ANY) return new PatternSearch(Pattern.compile(".+", Pattern.DOTALL));
        if (condition.text().isEmpty()) return null;

        int flags = condition.exactCase() ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        if (condition.match() == FilterMatch.CONTAINS) flags |= Pattern.LITERAL;
        return new PatternSearch(Pattern.compile(condition.text(), flags));
    }

    @FunctionalInterface
    private interface PartChange {

        ChatText apply(ChatText part);

    }

}
