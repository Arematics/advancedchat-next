package com.arematics.advancedchat.core.layout;

import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.core.PatternSearch;
import com.arematics.advancedchat.core.SearchText;
import org.jetbrains.annotations.NotNull;

public class TabFilter implements Predicate<ChatMessage> {

    private final Predicate<ChatMessage> condition;
    private final boolean valid;

    public TabFilter(@NotNull ChatTab tab, @NotNull BiPredicate<String, ChatMessage> found) {
        Predicate<ChatMessage> created;
        boolean understood = true;
        try {
            created = create(tab, found);
        } catch (PatternSyntaxException exception) {
            created = message -> false;
            understood = false;
        }
        this.condition = created;
        this.valid = understood;
    }

    @Override
    public boolean test(@NotNull ChatMessage message) {
        return condition.test(message);
    }

    public boolean isValid() {
        return valid;
    }

    private Predicate<ChatMessage> create(ChatTab tab, BiPredicate<String, ChatMessage> found) {
        return switch (tab.match()) {
            case ALL -> message -> true;
            case PLAYERS -> ChatMessage::isFromPlayer;
            case SERVER -> message -> message.source() == MessageSource.SERVER && !message.isFromPlayer();
            case CONTAINS -> contains(tab.text().toLowerCase(Locale.ROOT));
            case REGEX -> regex(Pattern.compile(tab.text()));
            case FILTER -> message -> tab.filters().stream().anyMatch(filter -> found.test(filter, message));
        };
    }

    private Predicate<ChatMessage> contains(String wanted) {
        if (wanted.isEmpty()) return message -> false;
        return message -> SearchText.of(message.original()).text().toLowerCase(Locale.ROOT).contains(wanted);
    }

    private Predicate<ChatMessage> regex(Pattern pattern) {
        if (pattern.pattern().isEmpty()) return message -> false;

        PatternSearch search = new PatternSearch(pattern);
        return message -> search.matches(message.original());
    }

}
