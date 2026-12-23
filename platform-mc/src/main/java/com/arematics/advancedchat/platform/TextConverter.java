package com.arematics.advancedchat.platform;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.platform.version.GameCalls;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import org.jetbrains.annotations.NotNull;

public class TextConverter {

    public @NotNull ChatText toChatText(@NotNull FormattedText component) {
        return toChatText(component, true);
    }

    public @NotNull ChatText toChatText(@NotNull FormattedText component, boolean legacyColors) {
        SpanCollector collector = new SpanCollector();
        GameCalls.visit(component, (style, content) -> {
            String visible = legacyColors ? content : ChatFormatting.stripFormatting(content);
            StringDecomposer.iterateFormatted(visible, style, collector);
        });
        return collector.finish();
    }

    public @NotNull Component toComponent(@NotNull ChatText text) {
        return append(Component.empty(), text);
    }

    public @NotNull Component toComponent(@NotNull ChatText text, int defaultColor) {
        return append(Component.empty().withColor(defaultColor & 0xFFFFFF), text);
    }

    private Component append(MutableComponent component, ChatText text) {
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

    private Boolean flag(boolean value) {
        return value ? Boolean.TRUE : null;
    }

    private final class SpanCollector implements FormattedCharSink {

        private final List<TextSpan> spans = new ArrayList<>();
        private final StringBuilder content = new StringBuilder();
        private Style current = Style.EMPTY;

        @Override
        public boolean accept(int position, Style style, int codePoint) {
            if (!style.equals(current)) {
                endSpan();
                current = style;
            }
            content.appendCodePoint(codePoint);
            return true;
        }

        private ChatText finish() {
            endSpan();
            return new ChatText(spans);
        }

        private void endSpan() {
            if (content.isEmpty()) return;

            spans.add(new TextSpan(content.toString(), toTextStyle(current)));
            content.setLength(0);
        }

    }

}
