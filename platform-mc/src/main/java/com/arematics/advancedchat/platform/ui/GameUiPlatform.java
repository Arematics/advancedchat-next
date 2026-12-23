package com.arematics.advancedchat.platform.ui;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.platform.GuiCanvas;
import com.arematics.advancedchat.platform.NativeStyle;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.platform.mixin.GuiGraphicsInvoker;
import com.arematics.advancedchat.platform.version.GameCalls;
import com.arematics.advancedchat.ui.TextBox;
import com.arematics.advancedchat.ui.TextFont;
import com.arematics.advancedchat.ui.UiPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;

class GameUiPlatform implements UiPlatform {

    private final Minecraft minecraft;
    private final TextConverter converter;
    private final Symbols symbols;
    private final ClientActions actions;
    private final TextFont font;

    GameUiPlatform(
            @NotNull Minecraft minecraft,
            @NotNull TextConverter converter,
            @NotNull Symbols symbols,
            @NotNull ClientActions actions
    ) {
        this.minecraft = minecraft;
        this.converter = converter;
        this.symbols = symbols;
        this.actions = actions;
        this.font = new GameFont(minecraft.font, converter);
    }

    @Override
    public @NotNull TextFont font() {
        return font;
    }

    @Override
    public int pixelScale() {
        return minecraft.getWindow().getGuiScale();
    }

    @Override
    public long millis() {
        return Util.getMillis();
    }

    @Override
    public void playClick() {
        GameCalls.playSound(minecraft, SoundEvents.UI_BUTTON_CLICK.value());
    }

    @Override
    public @NotNull TextBox createTextBox(@NotNull TextBox.Setup setup) {
        return new GameTextBox(minecraft.font, converter, symbols, setup);
    }

    @Override
    public void showTooltip(@NotNull Canvas canvas, @NotNull ChatText text, int mouseX, int mouseY) {
        GuiGraphicsExtractor graphics = ((GuiCanvas) canvas).graphics();
        var lines = minecraft.font.split(converter.toComponent(text), Integer.MAX_VALUE);
        graphics.setTooltipForNextFrame(minecraft.font, lines, mouseX, mouseY);
    }

    @Override
    public boolean explain(@NotNull Canvas canvas, @NotNull TextStyle style, int mouseX, int mouseY) {
        if (!(style.handle() instanceof NativeStyle(Style nativeStyle))) return false;
        if (nativeStyle.getHoverEvent() == null) return false;

        ((GuiGraphicsInvoker) ((GuiCanvas) canvas).graphics())
                .advancedchat$explain(minecraft.font, nativeStyle, mouseX, mouseY);
        return true;
    }

    @Override
    public boolean click(@NotNull TextStyle style) {
        if (!(style.handle() instanceof NativeStyle(Style nativeStyle))) return false;
        if (nativeStyle.getClickEvent() == null) return false;

        actions.performClick(style.handle());
        return true;
    }

}
