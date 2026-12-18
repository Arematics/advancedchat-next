package com.arematics.advancedchat.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.NotNull;

/** Converts between Minecraft components and the text model without losing click, hover or font data. */
public class TextConverter {

    public @NotNull ChatText toChatText(@NotNull Component component) {
        List<TextSpan> spans = new ArrayList<>();
        component.visit((style, content) -> {
            if (!content.isEmpty()) spans.add(new TextSpan(content, toTextStyle(style)));
            return Optional.empty();
        }, Style.EMPTY);
        return new ChatText(spans);
    }

    public @NotNull Component toComponent(@NotNull ChatText text) {
        MutableComponent component = Component.empty();
        for (TextSpan span : text.spans()) {
            component.append(Component.literal(span.content()).withStyle(toStyle(span.style())));
        }
        return component;
    }

    public @NotNull Style toStyle(@NotNull TextStyle style) {
        Style base = style.handle() instanceof NativeStyle(Style nativeStyle) ? nativeStyle : Style.EMPTY;
        Integer color = style.color();
        return base.withColor(color == null ? null : TextColor.fromRgb(color))
                .withBold(flag(style.bold()))
                .withItalic(flag(style.italic()))
                .withUnderlined(flag(style.underlined()))
                .withStrikethrough(flag(style.strikethrough()))
                .withObfuscated(flag(style.obfuscated()));
    }

    private TextStyle toTextStyle(Style style) {
        TextColor color = style.getColor();
        Style remaining = style.withColor((TextColor) null)
                .withBold(null)
                .withItalic(null)
                .withUnderlined(null)
                .withStrikethrough(null)
                .withObfuscated(null);

        return new TextStyle(
                color == null ? null : color.getValue(),
                style.isBold(),
                style.isItalic(),
                style.isUnderlined(),
                style.isStrikethrough(),
                style.isObfuscated(),
                remaining.isEmpty() ? null : new NativeStyle(remaining)
        );
    }

    /** An unset flag keeps the style equal to one that never had it. */
    private Boolean flag(boolean value) {
        return value ? Boolean.TRUE : null;
    }

}
