package com.arematics.advancedchat.ui;

import java.util.List;
import com.arematics.advancedchat.api.ui.Palette;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.ParentUIComponent;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

/** One line of a list. It gets lighter below the mouse, and its hint appears below it. */
class EntryRow extends FlowLayout {

    private static final Insets PADDING = Insets.of(1, 1, 8, 6);

    private static final int HINT_WIDTH = 220;
    private static final int HINT_PADDING = 5;
    private static final int LINE_GAP = 2;

    private final Theme theme;
    private final ParentUIComponent content;
    private final Component hint;

    /** @param hint may be empty */
    EntryRow(
            @NotNull Theme theme,
            @NotNull Sizing width,
            @NotNull ParentUIComponent content,
            @NotNull Component hint
    ) {
        super(width, Sizing.content(), Algorithm.HORIZONTAL);
        this.theme = theme;
        this.content = content;
        this.hint = hint;
        // All lines are equally high, whatever is in them
        child(UIContainers.verticalFlow(Sizing.fixed(0), Sizing.fixed(Theme.CONTROL_HEIGHT)));
        child(content);
        padding(PADDING);
        verticalAlignment(VerticalAlignment.CENTER);
    }

    @Override
    public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
        // Controls in it have to stand out from both colors
        float light = isInBoundingBox(mouseX, mouseY) ? 0.5f : 0;
        int color = Glide.mix(light, theme.look().card(), theme.look().control());
        theme.box(graphics, x, y, width, height, Theme.RADIUS, color);
        super.draw(graphics, mouseX, mouseY, partialTicks, delta);
    }

    /** Not on the controls, there it would only be in the way. */
    @Override
    public boolean shouldDrawTooltip(double mouseX, double mouseY) {
        if (hint.getString().isEmpty() || !isInBoundingBox(mouseX, mouseY)) return false;
        return content.children().stream()
                .filter(child -> !(child instanceof LabelComponent))
                .noneMatch(child -> child.isInBoundingBox(mouseX, mouseY));
    }

    /** Stays in one place while the mouse moves along the line. */
    @Override
    public void drawTooltip(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
        if (!shouldDrawTooltip(mouseX, mouseY)) return;

        Font font = FlatButton.font();
        int room = Math.min(HINT_WIDTH, graphics.guiWidth() - 2 * HINT_PADDING);
        List<FormattedCharSequence> lines = font.split(hint, room);
        int lineHeight = font.lineHeight + LINE_GAP;
        int hintWidth = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * HINT_PADDING;
        int hintHeight = lines.size() * lineHeight - LINE_GAP + 2 * HINT_PADDING;
        int left = Math.max(0, Math.min(x + HINT_PADDING, graphics.guiWidth() - hintWidth));
        boolean fitsBelow = y + height + 1 + hintHeight <= graphics.guiHeight();
        int top = fitsBelow ? y + height + 1 : y - 1 - hintHeight;
        theme.outlined(
                graphics, left, top, hintWidth, hintHeight, theme.look().controlPointed(), theme.look().background()
        );
        for (int line = 0; line < lines.size(); line++) {
            graphics.text(
                    font, lines.get(line),
                    left + HINT_PADDING, top + HINT_PADDING + line * lineHeight, Palette.TEXT, false
            );
        }
    }

}
