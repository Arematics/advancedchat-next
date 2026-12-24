package com.arematics.advancedchat.ui.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.Test;

class SymbolCodesTest {

    private final SymbolCodes codes = new SymbolCodes(
            name -> name.startsWith("item/") ? TextStyle.EMPTY.withColor(7) : null
    );

    @Test
    void everySymbolIsOneCharacterAndKeepsItsName() {
        String shown = codes.encode("a :item/one: :item/two: :item/one: :other/x:");

        assertEquals("a X X X :other/x:".length() + 3, shown.length());
        assertTrue(codes.hasSymbols(shown));
        assertEquals("a :item/one: :item/two: :item/one: :other/x:", codes.decode(shown));
    }

    @Test
    void showsSymbolsInTheirStyle() {
        assertEquals("b" + Symbols.PLACEHOLDER, codes.show(codes.encode("b:item/one:")).plain());
        assertEquals(7, codes.show(codes.encode("b:item/one:")).spans().getLast().style().color());
        assertFalse(codes.hasSymbols("b:item/one:"));
    }

}
