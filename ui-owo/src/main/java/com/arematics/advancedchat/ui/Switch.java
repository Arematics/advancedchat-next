package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.ui.Palette;
import io.wispforest.owo.ui.component.CheckboxComponent;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Still a checkbox for the keyboard and the narrator. */
class Switch extends CheckboxComponent {

    private static final int WIDTH = 22;
    private static final int HEIGHT = 12;
    private static final int KNOB = 8;
    private static final int GAP = 5;

    private final Theme theme;
    private final Glide on;

    Switch(@NotNull Theme theme, @NotNull Component text, boolean value) {
        super(text);
        this.theme = theme;
        this.on = new Glide(value);
        checked(value);
        int textWidth = FlatButton.font().width(text);
        sizing(Sizing.fixed(WIDTH + (textWidth == 0 ? 0 : GAP + textWidth)), Sizing.fixed(Theme.CONTROL_HEIGHT));
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        float progress = on.towards(selected());
        int top = getY() + (height - HEIGHT) / 2;
        int margin = (HEIGHT - KNOB) / 2;
        int off = isHovered ? theme.look().controlPointed() : theme.look().control();
        int knob = getX() + margin + Math.round(progress * (WIDTH - 2 * margin - KNOB));
        theme.box(graphics, getX(), top, WIDTH, HEIGHT, HEIGHT / 2, Glide.mix(progress, off, theme.look().accent()));
        theme.box(
                graphics, knob, top + margin, KNOB, KNOB, KNOB / 2,
                Glide.mix(progress, Palette.MUTED_TEXT, 0xFFFFFFFF)
        );

        int textTop = getY() + (height - Theme.TEXT_HEIGHT) / 2;
        graphics.text(FlatButton.font(), getMessage(), getX() + WIDTH + GAP, textTop, Palette.TEXT, false);
    }

}
