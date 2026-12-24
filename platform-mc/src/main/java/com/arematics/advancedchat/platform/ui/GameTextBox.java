package com.arematics.advancedchat.platform.ui;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.platform.version.GameCalls;
import com.arematics.advancedchat.ui.KeyPress;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.TextBox;
import com.arematics.advancedchat.ui.control.SymbolCodes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The input of the game without its box, which can show symbols inside the text. */
class GameTextBox extends EditBox implements TextBox {

    private static final int PADDING = 4;

    private final TextConverter converter;
    private final Setup setup;
    private final SymbolCodes codes;
    private boolean drawing;

    GameTextBox(@NotNull Font font, @NotNull TextConverter converter, @NotNull Symbols symbols, @NotNull Setup setup) {
        super(font, 0, 0, 0, 0, Component.empty());
        this.converter = converter;
        this.setup = setup;
        this.codes = new SymbolCodes(symbols);
        setMaxLength(setup.maxLength());
        setTextShadow(false);
        setTextColor(Palette.TEXT);
        setHint(Component.literal(setup.hint()).withStyle(ChatFormatting.DARK_GRAY));
        setResponder(text -> setup.onChange().accept(codes.decode(text)));
        if (setup.symbols()) addFormatter((visible, start) -> format(visible));
    }

    @Override
    public void setText(@NotNull String text) {
        setValue(text);
        moveCursorToStart(false);
    }

    @Override
    public void insert(@NotNull String text) {
        insertText(text);
    }

    @Override
    public void place(int x, int y, int width, int height) {
        setRectangle(width, height, x, y);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused) GameCalls.startEditing(this);
    }

    @Override
    public void draw(@NotNull Canvas canvas, int mouseX, int mouseY) {
        GuiGraphicsExtractor graphics = ((GuiCanvas) canvas).graphics();
        drawing = true;
        if (setup.symbols()) {
            canvas.clipped(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, () ->
                    GameCalls.draw(this, graphics, mouseX, mouseY));
        } else {
            GameCalls.draw(this, graphics, mouseX, mouseY);
        }
        drawing = false;
    }

    @Override
    public void press(@NotNull Press press) {
        if (event(press.event()) instanceof MouseButtonEvent event) mouseClicked(event, press.doubled());
    }

    @Override
    public void drag(@NotNull Press press) {
        if (event(press.event()) instanceof MouseButtonEvent event) mouseDragged(event, 0, 0);
    }

    @Override
    public void release(@NotNull Press press) {
        if (event(press.event()) instanceof MouseButtonEvent event) mouseReleased(event);
    }

    @Override
    public boolean key(@NotNull KeyPress press) {
        return event(press.event()) instanceof KeyEvent event && keyPressed(event);
    }

    @Override
    public void type(@NotNull NativeHandle character) {
        Object event = event(character);
        if (event instanceof CharacterEvent typed) charTyped(typed);
        if (event == null || event instanceof PreeditEvent) preeditUpdated((PreeditEvent) event);
    }

    private static @Nullable Object event(NativeHandle handle) {
        return ((NativeEvent) handle).event();
    }

    @Override
    public void setValue(@NotNull String value) {
        super.setValue(encode(value));
    }

    @Override
    public void insertText(@NotNull String text) {
        String before = getValue();
        int cursor = getCursorPosition();
        super.insertText(encode(text));
        if (!setup.symbols()) return;

        String value = getValue();
        if (codes.decode(value).length() > setup.maxLength()) {
            replace(before, cursor);
            return;
        }

        String changed = encode(value);
        if (changed.equals(value)) return;

        String rest = value.substring(getCursorPosition());
        replace(changed, changed.length() - (changed.endsWith(rest) ? rest.length() : 0));
    }

    private void replace(String value, int cursor) {
        super.setValue(value);
        setCursorPosition(cursor);
        setHighlightPos(cursor);
    }

    private String encode(String text) {
        return setup.symbols() ? codes.encode(text) : text;
    }

    private @Nullable FormattedCharSequence format(String visible) {
        return codes.hasSymbols(visible) ? converter.toComponent(codes.show(visible)).getVisualOrderText() : null;
    }

    @Override
    public @NotNull String getHighlighted() {
        return codes.decode(super.getHighlighted());
    }

    @Override
    protected @NotNull MutableComponent createNarrationMessage() {
        return Component.translatable("gui.narrate.editBox", getMessage(), codes.decode(getValue()));
    }

    @Override
    public boolean isBordered() {
        return !drawing && super.isBordered();
    }

    @Override
    public int getInnerWidth() {
        return getWidth() - 2 * PADDING;
    }

}
