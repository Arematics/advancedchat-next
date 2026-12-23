package com.arematics.advancedchat.core.layout;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.core.ChatWindow;
import com.arematics.advancedchat.core.HistoryListener;
import org.jetbrains.annotations.NotNull;

/** The messages of one tab with an own scroll position and the messages its player has not seen yet. */
class TabView implements HistoryListener {

    private final ChatWindow content;
    private final Map<UUID, ChatMessage> unread = new HashMap<>();
    private Predicate<ChatMessage> filter = message -> true;
    private Instant seenUntil;
    private boolean active;

    TabView(@NotNull ChatWindow content, @NotNull Instant now) {
        this.content = content;
        this.seenUntil = now;
    }

    @NotNull ChatWindow content() {
        return content;
    }

    int unread() {
        return unread.size();
    }

    void setFilter(@NotNull Predicate<ChatMessage> filter) {
        this.filter = filter;
        unread.values().removeIf(filter.negate());
        content.setFilter(filter);
    }

    void setActive(boolean active, @NotNull Instant now) {
        if (this.active || active) {
            unread.clear();
            seenUntil = now;
        }
        this.active = active;
    }

    @Override
    public void onAdded(@NotNull ChatMessage message) {
        content.onAdded(message);
        count(message);
    }

    @Override
    public void onChanged(@NotNull ChatMessage message) {
        content.onChanged(message);
        count(message);
    }

    @Override
    public void onRemoved(@NotNull ChatMessage message) {
        content.onRemoved(message);
        unread.remove(message.id());
    }

    private void count(ChatMessage message) {
        // After a server switch known messages are added again, they are not new
        if (active || !message.receivedAt().isAfter(seenUntil) || !filter.test(message)) return;
        unread.put(message.id(), message);
    }

}
