package com.arematics.advancedchat.ui.control;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.KeyPress;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.TextBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TextField extends Element {

    private static final String TAB = "    ";

    private final Theme theme;
    private final TextBox box;
    private final Consumer<String> onChange;
    private @Nullable String reported;

    /** @param setup its listener is only told about texts that differ from the last one */
    public TextField(@NotNull Theme theme, @NotNull Length wide, @NotNull String text, @NotNull TextBox.Setup setup) {
        super(wide, Length.fixed(Theme.CONTROL_HEIGHT));
        this.theme = theme;
        this.onChange = setup.onChange();
        this.box = theme.platform().createTextBox(new TextBox.Setup(
                setup.maxLength(), setup.hint(), setup.symbols(), this::changed
        ));
        box.setText(text);
        reported = text;
        setMargins(Insets.all(1));
    }

    private void changed(String text) {
        if (reported == null || text.equals(reported)) return;

        reported = text;
        onChange.accept(text);
    }

    public void setText(@NotNull String text) {
        box.setText(text);
    }

    public @NotNull TextBox box() {
        return box;
    }

    @Override
    protected void measure(int spaceWidth, int spaceHeight) {
        box.place(x(), y(), width(), height());
    }

    @Override
    protected void moveTo(int x, int y) {
        super.moveTo(x, y);
        box.place(x, y, width(), height());
    }

    @Override
    public void draw(@NotNull Frame frame) {
        UiTheme look = theme.look();
        int border = isFocused() ? look.accent() : isPointed() ? look.controlPointed() : look.outline();
        theme.outlined(frame.canvas(), x() - 1, y() - 1, width() + 2, height() + 2, border, look.field());
        box.draw(frame.canvas(), frame.mouseX(), frame.mouseY());
    }

    @Override
    protected boolean press(@NotNull Press press) {
        if (!press.left()) return false;

        box.press(press);
        return true;
    }

    @Override
    protected void drag(@NotNull Press press, double x, double y) {
        if (press.left()) box.drag(press);
    }

    @Override
    protected void release(@NotNull Press press) {
        if (press.left()) box.release(press);
    }

    @Override
    protected boolean key(@NotNull KeyPress press) {
        if (press.key() != KeyPress.Key.TAB) return box.key(press);

        box.insert(TAB);
        return true;
    }

    @Override
    protected boolean type(@NotNull NativeHandle character) {
        box.type(character);
        return true;
    }

    @Override
    protected boolean canFocus() {
        return true;
    }

    @Override
    protected boolean takesKeysFirst() {
        return true;
    }

    @Override
    protected void focusChanged(boolean focused) {
        box.setFocused(focused);
    }

    @Override
    protected @NotNull Cursor cursor() {
        return Cursor.TEXT;
    }

}
