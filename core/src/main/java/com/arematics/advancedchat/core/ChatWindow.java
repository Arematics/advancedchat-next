package com.arematics.advancedchat.core;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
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
    private static final int UNREAD_COLOR = 0xFFFFAA00;
    private static final int MARK_COLOR = 0x40FFFFFF;
    private static final TextStyle COUNT_STYLE = TextStyle.EMPTY.withColor(0xAAAAAA);

    private final MessageHistory history;
    private final TextMeasurer measurer;
    private final LineWrapper wrapper;
    private final InstantSource clock;
    private final List<Line> lines = new ArrayList<>();
    private ChatStyle style;
    private Predicate<ChatMessage> filter = message -> true;
    private int width;
    private int page = 1;
    private int scrolled;
    private int unread;
    private @Nullable ChatMessage marked;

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

        if (!area.focused()) return;
        drawScrollbar(canvas, area);
        drawUnread(canvas, area);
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

    /** @param amount positive to see older messages */
    public void scroll(int amount) {
        scrolled = Math.clamp(scrolled + (long) amount, 0, Math.max(0, lines.size() - page));
        if (scrolled == 0) unread = 0;
    }

    public void scrollToEnd() {
        scrolled = 0;
        unread = 0;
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
        unread++;
    }

    @Override
    public void onChanged(@NotNull ChatMessage message) {
        replace(message, wrap(message));
    }

    @Override
    public void onRemoved(@NotNull ChatMessage message) {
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

        ChatText text = style.time(message.receivedAt()).append(message.display());
        if (message.count() > 1) text = text.append(ChatText.of(" (" + message.count() + ")", COUNT_STYLE));

        UUID head = headOf(message);
        int indent = head == null ? 0 : HEAD_SIZE + HEAD_GAP;
        List<Line> wrapped = new ArrayList<>();
        for (ChatText line : wrapper.wrap(text, Math.max(1, width - indent))) {
            wrapped.add(new Line(message, line, indent, wrapped.isEmpty() ? head : null));
        }
        return wrapped;
    }

    /** Players known only by their name have none, since nobody can tell their skin. */
    private @Nullable UUID headOf(ChatMessage message) {
        return style.heads() && message.sender() != null ? message.sender().id() : null;
    }

    private float opacity(ChatMessage message, Instant now) {
        double age = (double) Duration.between(message.receivedAt(), now).toMillis() / style.visibleTime().toMillis();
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
        if (line.head != null) canvas.head(line.head, 0, textTop, HEAD_SIZE, textOpacity);
        canvas.text(line.text, line.indent, textTop, argb(WHITE, textOpacity));
    }

    private void drawScrollbar(Canvas canvas, ChatArea area) {
        if (lines.size() <= page) return;

        int track = page * area.lineHeight();
        int height = Math.max(area.lineHeight(), track * page / lines.size());
        int offset = (track - height) * scrolled / (lines.size() - page);
        int color = unread > 0 ? UNREAD_COLOR : SCROLLBAR_COLOR;
        int left = width + MARGIN_RIGHT - SCROLLBAR_WIDTH;
        canvas.fill(left, area.bottom() - offset - height, SCROLLBAR_WIDTH, height, color);
    }

    private void drawUnread(Canvas canvas, ChatArea area) {
        if (unread == 0) return;

        String label = "↓ " + unread;
        int left = width + MARGIN_RIGHT - SCROLLBAR_WIDTH - measurer.width(label, TextStyle.EMPTY);
        canvas.text(ChatText.of(label), left, area.bottom() + 2, UNREAD_COLOR);
    }

    private int faded(int argb, float opacity) {
        return argb(argb & 0xFFFFFF, (argb >>> 24) / 255f * opacity);
    }

    private int argb(int rgb, float opacity) {
        return Math.round(opacity * 255) << 24 | rgb;
    }

    /** @param head only in the first line of a message */
    private record Line(ChatMessage message, ChatText text, int indent, @Nullable UUID head) {

        private boolean belongsTo(ChatMessage other) {
            return message.id().equals(other.id());
        }

    }

}
