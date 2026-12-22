package com.arematics.advancedchat.core.layout;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Players;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.core.ColorCodes;
import com.arematics.advancedchat.core.SenderFinder;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterMatch;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Messages nobody has written, so a preview shows what its tabs and filters are for. */
public class SampleMessages {

    private static final int MAX_LINES = 14;
    /** Longer texts are hardly a tag in front of a message. */
    private static final int MAX_TAG = 40;
    private static final String TAG_ENDS = "])}>:»|┃";
    private static final Duration PAUSE = Duration.ofMinutes(1);

    private final Translator translator;
    private final Symbols symbols;
    private final SenderFinder senders = new SenderFinder(new Everybody());

    public SampleMessages(@NotNull Translator translator, @NotNull Symbols symbols) {
        this.translator = translator;
        this.symbols = symbols;
    }

    /** @return some chat, and something for every tab and filter that looks for a plain text */
    public @NotNull List<ChatMessage> of(@NotNull List<ChatTab> tabs, @NotNull List<ChatFilter> filters) {
        Set<String> searched = new LinkedHashSet<>();
        tabs.stream().filter(tab -> tab.match() == TabMatch.CONTAINS).map(ChatTab::text).forEach(searched::add);
        filters.stream()
                .map(ChatFilter::condition)
                .filter(condition -> condition.match() == FilterMatch.CONTAINS)
                .forEach(condition -> searched.add(condition.text()));

        List<String> lines = new ArrayList<>();
        lines.add("&bAlex&r: " + text("player"));
        lines.add("&bBen&r: " + text("answer"));
        lines.add("&e" + text("server"));
        searched.stream()
                .filter(tag -> !tag.isBlank() && tag.length() <= MAX_TAG)
                .limit(MAX_LINES - lines.size())
                .forEach(tag -> lines.add(line(tag.strip())));
        return of(lines);
    }

    /** @param lines may have color codes and names of symbols, as filters write them */
    public @NotNull List<ChatMessage> of(@NotNull List<String> lines) {
        Instant start = Instant.now().minus(PAUSE.multipliedBy(lines.size()));
        List<ChatMessage> messages = new ArrayList<>();
        for (String line : lines) {
            ChatText text = new ChatText(ColorCodes.read(line).spans().stream()
                    .flatMap(span -> symbols.show(span.content(), span.style()).spans().stream())
                    .toList());
            Instant time = start.plus(PAUSE.multipliedBy(messages.size()));
            messages.add(senders.process(
                    ChatMessage.received(text, MessageSource.SERVER, time, null, null, null)
            ));
        }
        return messages;
    }

    private String line(String tag) {
        boolean isTag = TAG_ENDS.indexOf(tag.charAt(tag.length() - 1)) >= 0;
        return isTag ? tag + " &bAnna&r: " + text("tagged") : "&bAnna&r: " + tag;
    }

    private String text(String key) {
        return translator.translate("advancedchat.preview." + key);
    }

    /** Every name belongs to somebody, but to nobody who exists. Their heads are default skins. */
    private static class Everybody implements Players {

        @Override
        public @NotNull String ownName() {
            return "";
        }

        @Override
        public @NotNull Sender online(@NotNull String name) {
            return new Sender(new UUID(0, name.hashCode() & 0xFF), name);
        }

        @Override
        public @NotNull Collection<String> names() {
            return List.of();
        }

        @Override
        public @Nullable Sender linked(@NotNull NativeHandle handle) {
            return null;
        }

    }

}
