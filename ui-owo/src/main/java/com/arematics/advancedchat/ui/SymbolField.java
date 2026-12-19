package com.arematics.advancedchat.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows the symbols of a resource pack instead of their names. Each one is a single character for the text box, so the
 * cursor steps over it and one press deletes it. {@link #written} returns the names.
 */
class SymbolField extends TextField {

    /** The last private area of Unicode. Servers use the first one for their own characters. */
    private static final int FIRST_CODE = 0x100000;

    private final Symbols symbols;
    private final Function<ChatText, Component> textConverter;
    private final int maxLength;
    private final List<Symbol> known = new ArrayList<>();

    SymbolField(
            @NotNull Theme theme,
            @NotNull Sizing width,
            @NotNull Symbols symbols,
            @NotNull Function<ChatText, Component> textConverter,
            int maxLength
    ) {
        super(theme, width);
        this.symbols = symbols;
        this.textConverter = textConverter;
        this.maxLength = maxLength;
        addFormatter((visible, start) -> format(visible));
    }

    /** @param value of this text box */
    @NotNull String written(@NotNull String value) {
        if (value.codePoints().noneMatch(code -> symbolOf(code) != null)) return value;

        StringBuilder written = new StringBuilder();
        value.codePoints().forEach(code -> {
            Symbol symbol = symbolOf(code);
            if (symbol == null) {
                written.appendCodePoint(code);
            } else {
                written.append(':').append(symbol.name).append(':');
            }
        });
        return written.toString();
    }

    @Override
    public void setValue(@NotNull String value) {
        super.setValue(withSymbols(value));
    }

    @Override
    public void insertText(@NotNull String text) {
        String before = getValue();
        int cursor = getCursorPosition();
        super.insertText(withSymbols(text));
        String value = getValue();
        // The game only counts the characters in the box, but the names are what gets stored
        if (written(value).length() > maxLength) {
            replace(before, cursor);
            return;
        }

        String changed = withSymbols(value);
        if (changed.equals(value)) return;

        String rest = value.substring(getCursorPosition());
        replace(changed, changed.length() - (changed.endsWith(rest) ? rest.length() : 0));
    }

    /** For the clipboard, nobody else knows the characters of this text box. */
    @Override
    public @NotNull String getHighlighted() {
        return written(super.getHighlighted());
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        // Symbols are a little wider than the game expects
        graphics.enableScissor(getX() - 1, getY() - 1, getX() + width + 1, getY() + height + 1);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);
        graphics.disableScissor();
    }

    @Override
    protected @NotNull MutableComponent createNarrationMessage() {
        return Component.translatable("gui.narrate.editBox", getMessage(), written(getValue()));
    }

    private void replace(String value, int cursor) {
        super.setValue(value);
        setCursorPosition(cursor);
        setHighlightPos(cursor);
    }

    private String withSymbols(String text) {
        Matcher matcher = Symbols.WRITTEN.matcher(text);
        return matcher.replaceAll(match -> Matcher.quoteReplacement(characterOf(match)));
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

    /** @return null to let the game draw ordinary text */
    private @Nullable FormattedCharSequence format(String visible) {
        if (visible.codePoints().noneMatch(code -> symbolOf(code) != null)) return null;

        List<TextSpan> spans = visible.codePoints().mapToObj(code -> {
            Symbol symbol = symbolOf(code);
            return symbol == null ? new TextSpan(Character.toString(code), TextStyle.EMPTY)
                                  : new TextSpan(String.valueOf(Symbols.PLACEHOLDER), symbol.style);
        }).toList();
        return textConverter.apply(new ChatText(spans)).getVisualOrderText();
    }

    private record Symbol(@NotNull String name, @NotNull TextStyle style) {

    }

}
