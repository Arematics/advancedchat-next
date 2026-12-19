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

/** Decides which messages belong to a tab. Always looks at the original text, so decorations do not matter. */
public class TabFilter implements Predicate<ChatMessage> {

    private final Predicate<ChatMessage> condition;
    private final boolean valid;

    /** @param found tells whether the filter with this id finds a message */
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

    /** @return false if the pattern has a mistake, such a tab stays empty */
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
        // An unfinished tab would otherwise catch every message
        if (wanted.isEmpty()) return message -> false;
        return message -> SearchText.of(message.original()).text().toLowerCase(Locale.ROOT).contains(wanted);
    }

    private Predicate<ChatMessage> regex(Pattern pattern) {
        if (pattern.pattern().isEmpty()) return message -> false;

        PatternSearch search = new PatternSearch(pattern);
        return message -> search.matches(message.original());
    }

}
