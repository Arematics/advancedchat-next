package com.arematics.advancedchat.core.filter;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import com.arematics.advancedchat.api.extension.MessageProcessor;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Runs the filters of the player on every new message. */
public class Filters implements MessageProcessor {

    private static final int BACKGROUND_ALPHA = 0x99000000;
    /** A server sending many lines at once must not play one sound for each of them. */
    private static final Duration SOUND_PAUSE = Duration.ofMillis(100);

    private final Supplier<String> server;
    private final Notifier notifier;
    private final InstantSource clock;
    private final Map<String, Integer> hits = new HashMap<>();
    private List<ChatFilter> filters;
    private List<ChatFilter> serverFilters = List.of();
    private FilterRun run;
    private Instant lastSound = Instant.MIN;

    /** @param server gives the address of the current server, or an empty text */
    public Filters(
            @NotNull List<ChatFilter> filters,
            @NotNull Supplier<String> server,
            @NotNull Notifier notifier,
            @NotNull InstantSource clock
    ) {
        this.server = server;
        this.notifier = notifier;
        this.clock = clock;
        this.filters = List.copyOf(filters);
        this.run = new FilterRun(this.filters);
    }

    public @NotNull List<ChatFilter> list() {
        return filters;
    }

    /** @return also those of the current server */
    public @NotNull List<ChatFilter> all() {
        return Stream.concat(serverFilters.stream(), filters.stream()).toList();
    }

    /** @return false for a filter that is turned off or does not exist */
    public boolean finds(@NotNull String id, @NotNull ChatMessage message) {
        return run.finds(id, message, server());
    }

    /** Takes effect for new messages. */
    public void set(@NotNull List<ChatFilter> filters) {
        this.filters = List.copyOf(filters);
        refresh();
    }

    /** Filters of the current server. They work before those of the player, who does not see them in the own list. */
    public void setServerFilters(@NotNull List<ChatFilter> filters) {
        this.serverFilters = List.copyOf(filters);
        refresh();
    }

    private void refresh() {
        run = new FilterRun(all());
    }

    /** @return how many messages a filter has found since the start of the game */
    public int hits(@NotNull String id) {
        return hits.getOrDefault(id, 0);
    }

    @NotNull String server() {
        return server.get();
    }

    public @Nullable FilterProblem problem(@NotNull String id) {
        return run.problem(id);
    }

    @Override
    public @Nullable ChatMessage process(@NotNull ChatMessage message) {
        FilterResult result = run.apply(message, server());
        if (result.applied().isEmpty()) return message;

        result.applied().stream().map(ChatFilter::id).distinct().forEach(id -> hits.merge(id, 1, Integer::sum));
        result.applied().stream().distinct().forEach(filter -> notify(filter, result.text()));
        return result.isHidden() ? null : show(message, result);
    }

    static @NotNull ChatMessage show(@NotNull ChatMessage message, @NotNull FilterResult result) {
        ChatMessage changed = message.withDisplay(result.text());
        Integer background = result.background();
        return background == null ? changed : changed.withBackground(BACKGROUND_ALPHA | background);
    }

    private void notify(ChatFilter filter, ChatText text) {
        FilterAction action = filter.action();
        switch (action.notice()) {
            case ACTION_BAR -> notifier.showActionBar(text);
            case TOAST -> notifier.showToast(ChatText.of(filter.name()), text);
            case NONE -> {
            }
        }
        if (action.narrate()) notifier.narrate(text.plain());
        if (!action.sound().isEmpty()) playSound(action.sound());
    }

    private void playSound(String sound) {
        Instant now = clock.instant();
        if (now.isBefore(lastSound.plus(SOUND_PAUSE))) return;

        lastSound = now;
        notifier.playSound(sound);
    }

}
