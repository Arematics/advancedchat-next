package com.arematics.advancedchat.platform.ui;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.ui.TextFont;
import net.minecraft.client.gui.Font;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

class GameFont implements TextFont {

    private final Font font;
    private final TextConverter converter;

    GameFont(@NotNull Font font, @NotNull TextConverter converter) {
        this.font = font;
        this.converter = converter;
    }

    @Override
    public int width(@NotNull ChatText text) {
        return font.width(converter.toComponent(text));
    }

    @Override
    public int lineHeight() {
        return font.lineHeight;
    }

    @Override
    public @NotNull List<ChatText> wrap(@NotNull ChatText text, int width) {
        return font.splitIgnoringLanguage(converter.toComponent(text), width).stream()
                .map(converter::toChatText)
                .toList();
    }

    @Override
    public @NotNull String cut(@NotNull String text, int width) {
        return font.plainSubstrByWidth(text, width);
    }

    @Override
    public @Nullable TextStyle styleAt(@NotNull ChatText line, int x) {
        if (x < 0) return null;

        List<TextSpan> spans = line.spans();
        for (int index = 0; index < spans.size(); index++) {
            if (x < width(new ChatText(spans.subList(0, index + 1)))) return spans.get(index).style();
        }
        return null;
    }

}
