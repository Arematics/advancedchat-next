package com.arematics.advancedchat.ui;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;

/** An input for one line of text. The game brings its own, with a cursor, the clipboard and input methods. */
public interface TextBox {

    /** Shows a text from its start on. */
    void setText(@NotNull String text);

    /** Writes at the cursor, as if the player typed it. */
    void insert(@NotNull String text);

    void place(int x, int y, int width, int height);

    void setFocused(boolean focused);

    /** Draws the text and the cursor. The box around them is not part of it. */
    void draw(@NotNull Canvas canvas, int mouseX, int mouseY);

    void press(@NotNull Press press);

    void drag(@NotNull Press press);

    void release(@NotNull Press press);

    /** @return whether the key meant something */
    boolean key(@NotNull KeyPress press);

    void type(@NotNull NativeHandle character);

    /**
     * @param hint     shown while it is empty
     * @param symbols  whether names of symbols are shown as symbols, the text itself keeps the names
     * @param onChange gets the text after each change, also after {@link #setText}
     */
    record Setup(int maxLength, @NotNull String hint, boolean symbols, @NotNull Consumer<String> onChange) {

    }

}
