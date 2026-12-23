package com.arematics.advancedchat.ui.control;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a text input show symbols. It can only hold characters, so every symbol gets a private one while the player
 * edits the text, and becomes its written name again afterwards.
 */
public class SymbolCodes {

    private static final int FIRST_CODE = 0x100000;

    private final Symbols symbols;
    private final List<Symbol> known = new ArrayList<>();

    public SymbolCodes(@NotNull Symbols symbols) {
        this.symbols = symbols;
    }

    public @NotNull String encode(@NotNull String text) {
        Matcher matcher = Symbols.WRITTEN.matcher(text);
        return matcher.replaceAll(match -> Matcher.quoteReplacement(characterOf(match)));
    }

    public @NotNull String decode(@NotNull String text) {
        if (!hasSymbols(text)) return text;

        StringBuilder written = new StringBuilder();
        text.codePoints().forEach(code -> {
            Symbol symbol = symbolOf(code);
            if (symbol == null) {
                written.appendCodePoint(code);
            } else {
                written.append(':').append(symbol.name).append(':');
            }
        });
        return written.toString();
    }

    public @NotNull ChatText show(@NotNull String text) {
        return new ChatText(text.codePoints().mapToObj(code -> {
            Symbol symbol = symbolOf(code);
            return symbol == null ? new TextSpan(Character.toString(code), TextStyle.EMPTY)
                                  : new TextSpan(String.valueOf(Symbols.PLACEHOLDER), symbol.style);
        }).toList());
    }

    public boolean hasSymbols(@NotNull String text) {
        return text.codePoints().anyMatch(code -> symbolOf(code) != null);
    }

    private String characterOf(MatchResult match) {
        String name = match.group(1);
        int index = known.stream().map(Symbol::name).toList().indexOf(name);
        if (index < 0) {
            TextStyle style = symbols.find(name);
            if (style == null) return match.group();

            index = known.size();
            known.add(new Symbol(name, style));
        }
        return Character.toString(FIRST_CODE + index);
    }

    private @Nullable Symbol symbolOf(int code) {
        int index = code - FIRST_CODE;
        return index >= 0 && index < known.size() ? known.get(index) : null;
    }

    private record Symbol(@NotNull String name, @NotNull TextStyle style) {

    }

}
