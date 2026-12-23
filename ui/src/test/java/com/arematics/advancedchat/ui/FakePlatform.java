package com.arematics.advancedchat.ui;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;

/** A game without a game. Every character is 6 pixels wide, a typed one arrives as {@link Typed}. */
public class FakePlatform implements UiPlatform, TextFont {

    private static final int CHARACTER = 6;

    public final List<String> tooltips = new ArrayList<>();
    public int clicks;
    public boolean typesText;
    public long millis;

    @Override
    public TextFont font() {
        return this;
    }

    @Override
    public int pixelScale() {
        return 2;
    }

    @Override
    public long millis() {
        return millis;
    }

    @Override
    public void playClick() {
        clicks++;
    }

    @Override
    public TextBox createTextBox(TextBox.Setup setup) {
        return new FakeBox(setup);
    }

    @Override
    public void showTooltip(Canvas canvas, ChatText text, int mouseX, int mouseY) {
        tooltips.add(text.plain());
    }

    @Override
    public boolean explain(Canvas canvas, TextStyle style, int mouseX, int mouseY) {
        return false;
    }

    @Override
    public boolean click(TextStyle style) {
        return false;
    }

    @Override
    public int width(ChatText text) {
        return text.plain().length() * CHARACTER;
    }

    @Override
    public int lineHeight() {
        return 9;
    }

    @Override
    public List<ChatText> wrap(ChatText text, int width) {
        List<ChatText> lines = new ArrayList<>();
        int perLine = Math.max(1, width / CHARACTER);
        int length = text.plain().length();
        for (int start = 0; start < length; start += Math.min(perLine, length - start)) {
            lines.add(text.slice(start, start + Math.min(perLine, length - start)));
        }
        return lines;
    }

    @Override
    public String cut(String text, int width) {
        return text.substring(0, Math.min(text.length(), width / CHARACTER));
    }

    @Override
    public TextStyle styleAt(ChatText line, int x) {
        return null;
    }

    public record Typed(String text) implements NativeHandle {

    }

    private class FakeBox implements TextBox {

        private final Setup setup;
        private String text = "";

        private FakeBox(Setup setup) {
            this.setup = setup;
        }

        @Override
        public void setText(String text) {
            this.text = text;
            setup.onChange().accept(text);
        }

        @Override
        public void insert(String added) {
            setText(text + added);
        }

        @Override
        public void place(int x, int y, int width, int height) {
        }

        @Override
        public void setFocused(boolean focused) {
            typesText = focused;
        }

        @Override
        public void draw(Canvas canvas, int mouseX, int mouseY) {
            canvas.label(text, 0, 0, 0);
        }

        @Override
        public void press(Press press) {
        }

        @Override
        public void drag(Press press) {
        }

        @Override
        public void release(Press press) {
        }

        @Override
        public boolean key(KeyPress press) {
            return false;
        }

        @Override
        public void type(NativeHandle character) {
            insert(((Typed) character).text());
        }

    }

}
