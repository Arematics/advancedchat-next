package com.arematics.advancedchat.core;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;

/** Breaks text at spaces and line breaks. Words may consist of several styles and are only split if they are too long. */
public class LineWrapper {

    /** Marks lines that continue a message. */
    private static final TextSpan INDENT = new TextSpan(" ", TextStyle.EMPTY);

    private final TextMeasurer measurer;

    public LineWrapper(@NotNull TextMeasurer measurer) {
        this.measurer = measurer;
    }

    /** @return at least one line, even for empty text */
    public @NotNull List<ChatText> wrap(@NotNull ChatText text, int maxWidth) {
        Wrapping wrapping = new Wrapping(maxWidth);
        for (TextSpan span : text.spans()) {
            wrapping.add(span);
        }
        return wrapping.finish();
    }

    private final class Wrapping {

        private final int maxWidth;
        private final int indentWidth = measurer.width(INDENT.content(), INDENT.style());
        private final List<ChatText> lines = new ArrayList<>();
        private final List<TextSpan> word = new ArrayList<>();
        private List<TextSpan> line = new ArrayList<>();
        private int wordWidth;
        private int lineWidth;
        private boolean lineEmpty = true;

        private Wrapping(int maxWidth) {
            this.maxWidth = maxWidth;
        }

        private void add(TextSpan span) {
            String content = span.content();
            int start = 0;
            for (int index = 0; index < content.length(); index++) {
                char character = content.charAt(index);
                if (character != ' ' && character != '\n') continue;

                addToWord(content.substring(start, index), span.style());
                endWord();
                if (character == '\n') {
                    endLine();
                } else {
                    addSpace(span.style());
                }
                start = index + 1;
            }
            addToWord(content.substring(start), span.style());
        }

        private List<ChatText> finish() {
            endWord();
            lines.add(new ChatText(line));
            return lines;
        }

        private void addToWord(String part, TextStyle style) {
            if (part.isEmpty()) return;

            word.add(new TextSpan(part, style));
            wordWidth += measurer.width(part, style);
        }

        private void addSpace(TextStyle style) {
            int width = measurer.width(" ", style);
            if (lineWidth + width > maxWidth) {
                continueOnNextLine();
                return;
            }
            addToLine(new TextSpan(" ", style), width);
        }

        private void endWord() {
            if (word.isEmpty()) return;

            if (lineWidth + wordWidth > maxWidth && !lineEmpty) continueOnNextLine();
            if (lineWidth + wordWidth > maxWidth) {
                word.forEach(this::addSplit);
            } else {
                word.forEach(part -> addToLine(part, 0));
                lineWidth += wordWidth;
            }
            word.clear();
            wordWidth = 0;
        }

        private void addSplit(TextSpan part) {
            part.content().codePoints().mapToObj(Character::toString).forEach(character -> {
                int width = measurer.width(character, part.style());
                if (lineWidth + width > maxWidth && !lineEmpty) continueOnNextLine();
                addToLine(new TextSpan(character, part.style()), width);
            });
        }

        private void addToLine(TextSpan part, int width) {
            lineEmpty = false;
            lineWidth += width;

            TextSpan last = line.isEmpty() ? null : line.getLast();
            if (last == null || !last.style().equals(part.style())) {
                line.add(part);
                return;
            }
            line.set(line.size() - 1, new TextSpan(last.content() + part.content(), last.style()));
        }

        private void continueOnNextLine() {
            endLine();
            line.add(INDENT);
            lineWidth = indentWidth;
        }

        private void endLine() {
            lines.add(new ChatText(line));
            line = new ArrayList<>();
            lineWidth = 0;
            lineEmpty = true;
        }

    }

}
