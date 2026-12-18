package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.Test;

class LineWrapperTest {

    private static final TextStyle BOLD = new TextStyle(null, true, false, false, false, false, null);

    private final LineWrapper wrapper = new LineWrapper(new FixedWidth());

    @Test
    void breaksAtSpacesAndIndentsFollowingLines() {
        assertEquals(List.of("hello ", " big ", " world"), wrap("hello big world", 7));
    }

    @Test
    void keepsShortAndEmptyText() {
        assertEquals(List.of("hello"), wrap("hello", 5));
        assertEquals(List.of(""), wrap("", 5));
    }

    @Test
    void keepsRepeatedSpaces() {
        assertEquals(List.of("a  b"), wrap("a  b", 10));
    }

    @Test
    void lineBreaksAreNotIndented() {
        assertEquals(List.of("a", "", "b"), wrap("a\n\nb", 10));
    }

    @Test
    void splitsWordsThatNeverFit() {
        assertEquals(List.of("a ", " bcd", " efg"), wrap("a bcdefg", 4));
    }

    @Test
    void neverSplitsSurrogatePairs() {
        assertEquals(List.of("😀", " 😀"), wrap("😀😀", 1));
    }

    @Test
    void wordsOfSeveralStylesStayTogether() {
        ChatText text = ChatText.of("hi [").append(ChatText.of("ok", BOLD)).append(ChatText.of("]"));

        List<ChatText> lines = wrapper.wrap(text, 7);

        assertEquals(List.of("hi ", " [ok]"), lines.stream().map(ChatText::plain).toList());
        assertEquals(BOLD, lines.get(1).spans().get(1).style());
    }

    private List<String> wrap(String text, int width) {
        return wrapper.wrap(ChatText.of(text), width).stream().map(ChatText::plain).toList();
    }

}
