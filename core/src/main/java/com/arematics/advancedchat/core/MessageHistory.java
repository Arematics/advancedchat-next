package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;

public class MessageHistory {

    private int capacity;
    private int stackRange;
    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<HistoryListener> listeners = new CopyOnWriteArrayList<>();

    public MessageHistory(int capacity, int stackRange) {
        configure(capacity, stackRange);
    }

    public final void configure(int capacity, int stackRange) {
        if (capacity < 1) throw new IllegalArgumentException("Capacity must be positive");
        this.capacity = capacity;
        this.stackRange = stackRange;
        trim();
    }

    public void addListener(@NotNull HistoryListener listener) {
        listeners.add(listener);
    }

    public @NotNull List<ChatMessage> messages() {
        return List.copyOf(messages);
    }

    public void add(@NotNull ChatMessage message) {
        if (stack(message)) return;

        append(message);
    }

    public void restore(@NotNull List<ChatMessage> previous) {
        clear();
        previous.forEach(this::append);
    }

    public boolean removeBySignature(@NotNull NativeHandle signature) {
        for (int index = messages.size() - 1; index >= 0; index--) {
            if (!signature.equals(messages.get(index).signature())) continue;

            removeAt(index);
            return true;
        }
        return false;
    }

    public void remove(@NotNull ChatMessage message) {
        for (int index = messages.size() - 1; index >= 0; index--) {
            if (!messages.get(index).id().equals(message.id())) continue;

            removeAt(index);
            return;
        }
    }

    public void clear() {
        while (!messages.isEmpty()) {
            removeAt(messages.size() - 1);
        }
    }

    private void append(ChatMessage message) {
        messages.add(message);
        listeners.forEach(listener -> listener.onAdded(message));
        trim();
    }

    private void trim() {
        while (messages.size() > capacity) {
            removeAt(0);
        }
    }

    private boolean stack(ChatMessage message) {
        if (message.signature() != null) return false;

        int oldest = Math.max(0, messages.size() - stackRange);
        for (int index = messages.size() - 1; index >= oldest; index--) {
            ChatMessage existing = messages.get(index);
            if (!isEqual(existing, message)) continue;

            ChatMessage stacked = existing.withRepeat(message);
            messages.set(index, stacked);
            listeners.forEach(listener -> listener.onChanged(stacked));
            return true;
        }
        return false;
    }

    private boolean isEqual(ChatMessage first, ChatMessage second) {
        return first.signature() == null
               && first.source() == second.source()
               && first.original().equals(second.original())
               && Objects.equals(first.sender(), second.sender())
               && Objects.equals(first.channel(), second.channel());
    }

    private void removeAt(int index) {
        ChatMessage removed = messages.remove(index);
        listeners.forEach(listener -> listener.onRemoved(removed));
    }

}
