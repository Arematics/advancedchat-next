package com.arematics.advancedchat.core;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A view on the history. Wrapped lines are cached and only the visible ones are drawn. */
public class ChatWindow implements HistoryListener {

    private static final int FADE_STEPS = 10;

    private static final int MARGIN_LEFT = 4;
    private static final int MARGIN_RIGHT = 8;
    private static final int INDICATOR_WIDTH = 2;
    private static final int SCROLLBAR_WIDTH = 2;
    private static final int HEAD_SIZE = 8;
    private static final int HEAD_GAP = 2;

    private static final int WHITE = 0xFFFFFF;
    private static final int SCROLLBAR_COLOR = 0xB0FFFFFF;
    private static final int MARK_COLOR = 0x40FFFFFF;
    private static final TextStyle COUNT_STYLE = TextStyle.EMPTY.withColor(0xAAAAAA);

    private final MessageHistory history;
    private final TextMeasurer measurer;
    private final LineWrapper wrapper;
    private final InstantSource clock;
    private final List<Line> lines = new ArrayList<>();
    /** Arrived below what the player is reading. */
    private final Set<UUID> unread = new HashSet<>();
    private ChatStyle style;
    private Predicate<ChatMessage> filter = message -> true;
    private int width;
    private int page = 1;
    private int scrolled;
    private @Nullable ChatMessage marked;
    private Instant revealed = Instant.MIN;

    public ChatWindow(
            @NotNull MessageHistory history,
            @NotNull TextMeasurer measurer,
            @NotNull InstantSource clock,
            @NotNull ChatStyle style
    ) {
        this.style = style;
        this.history = history;
        this.measurer = measurer;
        this.wrapper = new LineWrapper(measurer);
        this.clock = clock;
    }

    public void setStyle(@NotNull ChatStyle style) {
        if (this.style.equals(style)) return;

        this.style = style;
        rebuild();
    }

    public void draw(@NotNull Canvas canvas, @NotNull ChatArea area) {
        page = Math.max(1, area.lines());
        if (width != area.width()) {
            rebuild();
            width = area.width();
            history.messages().forEach(message -> lines.addAll(wrap(message)));
        }
        // Opening and closing the chat changes how many lines fit
        scroll(0);

        Instant now = clock.instant();
        for (int row = 0; row < Math.min(page, lines.size() - scrolled); row++) {
            Line line = lines.get(lines.size() - 1 - scrolled - row);
            float opacity = area.focused() ? 1 : opacity(line.message, now);
            if (opacity > 0) drawLine(canvas, area, line, area.bottom() - row * area.lineHeight(), opacity);
        }

        if (area.focused()) drawScrollbar(canvas, area);
    }

    /** @return the message at a height on the canvas, or null */
    public @Nullable ChatMessage messageAt(@NotNull ChatArea area, double y) {
        int row = (int) Math.floor((area.bottom() - y) / area.lineHeight());
        int index = lines.size() - 1 - scrolled - row;
        return row < 0 || row >= page || index < 0 ? null : lines.get(index).message;
    }

    /** Highlights one message, or none. */
    public void mark(@Nullable ChatMessage message) {
        marked = message;
    }

    /** Shows old messages again for a while, as if they had just arrived. */
    public void reveal() {
        revealed = clock.instant();
    }

    /** @param amount positive to see older messages */
    public void scroll(int amount) {
        scrolled = Math.clamp(scrolled + (long) amount, 0, Math.max(0, lines.size() - page));
        if (scrolled == 0) unread.clear();
    }

    public boolean isScrolled() {
        return scrolled > 0;
    }

    /** @return messages that arrived below what the player is reading */
    public int unread() {
        return unread.size();
    }

    public void scrollToEnd() {
        scrolled = 0;
        unread.clear();
    }

    public void setFilter(@NotNull Predicate<ChatMessage> filter) {
        this.filter = filter;
        rebuild();
    }

    @Override
    public void onAdded(@NotNull ChatMessage message) {
        List<Line> added = wrap(message);
        if (added.isEmpty()) return;

        lines.addAll(added);
        if (scrolled == 0) return;

        // Keep showing what the player is reading
        scrolled += added.size();
        unread.add(message.id());
    }

    @Override
    public void onChanged(@NotNull ChatMessage message) {
        replace(message, wrap(message));
    }

    @Override
    public void onRemoved(@NotNull ChatMessage message) {
        unread.remove(message.id());
        replace(message, List.of());
    }

    private void replace(ChatMessage message, List<Line> replacement) {
        int start = 0;
        while (start < lines.size() && !lines.get(start).belongsTo(message)) start++;
        int end = start;
        while (end < lines.size() && lines.get(end).belongsTo(message)) end++;
        if (start == end) return;

        boolean belowView = lines.size() - start <= scrolled;
        List<Line> previous = lines.subList(start, end);
        int difference = replacement.size() - previous.size();
        previous.clear();
        lines.addAll(start, replacement);
        scroll(belowView ? difference : 0);
    }

    /** Waits for the next frame, so hidden windows cost nothing. */
    private void rebuild() {
        width = 0;
        lines.clear();
        scrollToEnd();
    }

    private List<Line> wrap(ChatMessage message) {
        // The width is unknown until the first frame, which then builds all lines
        if (width == 0 || !filter.test(message)) return List.of();

        ChatText time = style.time(message.receivedAt());
        ChatText display = message.display();
        String plain = display.plain();
        int start = startOfOnlyLine(plain);
        ChatText text = display.slice(0, start).append(time).append(display.slice(start, plain.length()));
        if (message.count() > 1) text = text.append(ChatText.of(" (" + message.count() + ")", COUNT_STYLE));

        UUID head = headOf(message);
        if (head == null) {
            return wrapper.wrap(text, width).stream().map(line -> new Line(message, line, 0, null)).toList();
        }

        int room = HEAD_SIZE + HEAD_GAP;
        // Only without a time is there a column of heads that the text should not run into
        int indent = time.spans().isEmpty() ? room : 0;
        long headLine = plain.substring(0, start).lines().count();
        List<Line> wrapped = new ArrayList<>();
        for (ChatText line : wrapper.wrap(text, Math.max(1, width - room))) {
            wrapped.add(new Line(message, line, indent, wrapped.size() == headLine ? head(head, time, line) : null));
        }
        return wrapped;
    }

    /**
     * Servers put empty lines around a message to set it apart. The time would stand alone in the first one.
     *
     * @return where the text begins, or 0 if it has several lines, which look better below the time
     */
    private int startOfOnlyLine(String text) {
        String content = text.strip();
        return content.isEmpty() || content.contains("\n") ? 0 : text.lastIndexOf('\n', text.indexOf(content)) + 1;
    }

    /** The times of all messages stay below each other, so the head comes after it. */
    private Head head(UUID player, ChatText time, ChatText line) {
        int end = Math.min(time.plain().length(), line.plain().length());
        ChatText before = line.slice(0, end);
        int left = before.spans().stream().mapToInt(span -> measurer.width(span.content(), span.style())).sum();
        return new Head(player, before, left, line.slice(end, line.plain().length()));
    }

    /** Players known only by their name have none, since nobody can tell their skin. */
    private @Nullable UUID headOf(ChatMessage message) {
        return style.heads() && message.sender() != null ? message.sender().id() : null;
    }

    private float opacity(ChatMessage message, Instant now) {
        if (style.alwaysVisible()) return 1;

        Instant shown = message.receivedAt().isAfter(revealed) ? message.receivedAt() : revealed;
        double age = (double) Duration.between(shown, now).toMillis() / style.visibleTime().toMillis();
        double remaining = Math.clamp((1 - age) * FADE_STEPS, 0, 1);
        return (float) (remaining * remaining);
    }

    private void drawLine(Canvas canvas, ChatArea area, Line line, int bottom, float opacity) {
        int top = bottom - area.lineHeight();
        ChatMessage message = line.message;
        Integer background = message.background();
        int color = background == null ? argb(style.background(), area.backgroundOpacity() * opacity) : faded(background, opacity);
        canvas.fill(-MARGIN_LEFT, top, MARGIN_LEFT + width + MARGIN_RIGHT, area.lineHeight(), color);
        if (marked != null && line.belongsTo(marked)) {
            canvas.fill(-MARGIN_LEFT, top, MARGIN_LEFT + width + MARGIN_RIGHT, area.lineHeight(), MARK_COLOR);
        }

        float textOpacity = area.textOpacity() * opacity;
        if (style.indicators() && message.indicator() != null) {
            canvas.indicator(message.indicator(), -MARGIN_LEFT, top, INDICATOR_WIDTH, area.lineHeight(), textOpacity);
        }
        int textTop = bottom - area.textOffset();
        int textColor = argb(WHITE, textOpacity);
        Head head = line.head;
        if (head == null) {
            canvas.text(line.text, line.indent, textTop, textColor);
            return;
        }
        if (head.left > 0) canvas.text(head.before, 0, textTop, textColor);
        canvas.head(head.player, head.left, textTop, HEAD_SIZE, textOpacity);
        canvas.text(head.after, head.left + HEAD_SIZE + HEAD_GAP, textTop, textColor);
    }

    private void drawScrollbar(Canvas canvas, ChatArea area) {
        if (lines.size() <= page) return;

        int track = page * area.lineHeight();
        int height = Math.max(area.lineHeight(), track * page / lines.size());
        int offset = (track - height) * scrolled / (lines.size() - page);
        int left = width + MARGIN_RIGHT - SCROLLBAR_WIDTH;
        canvas.fill(left, area.bottom() - offset - height, SCROLLBAR_WIDTH, height, SCROLLBAR_COLOR);
    }

    private int faded(int argb, float opacity) {
        return argb(argb & 0xFFFFFF, (argb >>> 24) / 255f * opacity);
    }

    private int argb(int rgb, float opacity) {
        return Math.round(opacity * 255) << 24 | rgb;
    }

    /** @param head only in the first line of a message */
    private record Line(ChatMessage message, ChatText text, int indent, @Nullable Head head) {

        private boolean belongsTo(ChatMessage other) {
            return message.id().equals(other.id());
        }

    }

    /** @param left where it is, which is also the width of the text before it */
    private record Head(UUID player, ChatText before, int left, ChatText after) {

    }

}
