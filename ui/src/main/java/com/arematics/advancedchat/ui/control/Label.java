package com.arematics.advancedchat.ui.control;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.UiPlatform;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Label extends Element {

    private static final int LINE_GAP = 2;

    private final UiPlatform platform;
    private final ChatText text;
    private List<ChatText> lines = List.of();

    public Label(@NotNull UiPlatform platform, @NotNull ChatText text, @NotNull Length wide) {
        super(wide, Length.content());
        this.platform = platform;
        this.text = text;
    }

    @Override
    protected void measure(int spaceWidth, int spaceHeight) {
        lines = platform.font().wrap(text, wide().isContent() ? Integer.MAX_VALUE : width());
    }

    @Override
    protected int contentWidth() {
        return lines.stream().mapToInt(platform.font()::width).max().orElse(0);
    }

    @Override
    protected int contentHeight() {
        return lines.size() * lineHeight() - LINE_GAP;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        frame.canvas().layer(0, 1.0 / platform.pixelScale(), 1, false, canvas -> {
            for (int line = 0; line < lines.size(); line++) {
                canvas.label(lines.get(line), x(), y() + line * lineHeight(), Palette.TEXT);
            }
        });
    }

    @Override
    protected boolean press(@NotNull Press press) {
        TextStyle style = styleAt(press.x(), press.y());
        return style != null && platform.click(style);
    }

    @Override
    protected boolean showHint(@NotNull Frame frame) {
        TextStyle style = styleAt(frame.mouseX(), frame.mouseY());
        return style != null && platform.explain(frame.canvas(), style, frame.mouseX(), frame.mouseY())
                || super.showHint(frame);
    }

    private @Nullable TextStyle styleAt(double x, double y) {
        int distance = (int) y - y();
        int line = distance / lineHeight();
        boolean isBetweenLines = distance % lineHeight() >= platform.font().lineHeight();
        if (distance < 0 || line >= lines.size() || isBetweenLines) return null;

        return platform.font().styleAt(lines.get(line), (int) x - x());
    }

    private int lineHeight() {
        return platform.font().lineHeight() + LINE_GAP;
    }

}
