package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import org.jetbrains.annotations.NotNull;

public class FontMeasurer implements TextMeasurer {

    private final Font font;
    private final TextConverter converter;

    public FontMeasurer(@NotNull Font font, @NotNull TextConverter converter) {
        this.font = font;
        this.converter = converter;
    }

    @Override
    public int width(@NotNull String content, @NotNull TextStyle style) {
        return font.width(FormattedText.of(content, converter.toStyle(style)));
    }

    @Override
    public int lineHeight() {
        return font.lineHeight;
    }

}
