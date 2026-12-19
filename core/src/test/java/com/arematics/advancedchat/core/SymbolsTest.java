package com.arematics.advancedchat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.Test;

class SymbolsTest {

    private final Symbols symbols = name -> name.endsWith("friend")
            ? new TextStyle(null, false, false, false, false, false, new Symbol(name))
            : null;

    @Test
    void knownNamesBecomeSymbolsAndBack() {
        for (String text : new String[]{
                ":item/gui/friend: Alex", "^:rank:item/friend::item/gui/friend:$", "a:item/other::item/friend:b"
        }) {
            ChatText shown = symbols.show(text, TextStyle.EMPTY);
            assertEquals(text, SearchText.of(shown).text());
        }
        assertEquals("\uFFFC Alex", symbols.show(":item/gui/friend: Alex", TextStyle.EMPTY).plain());
        assertEquals("a:item/other:\uFFFCb", symbols.show("a:item/other::item/friend:b", TextStyle.EMPTY).plain());
    }

    @Test
    void ordinaryTextStays() {
        for (String text : new String[]{"", "friend", ":friend:", "12:30:15", "^:item/[^ :]+: ", "/a/friend:"}) {
            assertEquals(ChatText.of(text), symbols.show(text, TextStyle.EMPTY));
            assertEquals(text, Symbols.shorten(text));
        }
        assertEquals("friend Alex", Symbols.shorten(":item/gui/friend: Alex"));
    }

    private record Symbol(String symbol) implements NativeHandle {

    }

}
