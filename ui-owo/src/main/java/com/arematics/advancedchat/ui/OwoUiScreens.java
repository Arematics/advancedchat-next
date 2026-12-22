package com.arematics.advancedchat.ui;

import java.util.function.Function;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class OwoUiScreens implements UiScreens {

    private final Minecraft minecraft;
    private final Function<ChatText, Component> textConverter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private final Symbols symbols;
    private final Supplier<UiTheme> colors;

    /** The converters are passed in, so this module does not depend on one platform version. */
    public OwoUiScreens(
            @NotNull Minecraft minecraft,
            @NotNull Function<ChatText, Component> textConverter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases,
            @NotNull Symbols symbols,
            @NotNull Supplier<UiTheme> colors
    ) {
        this.minecraft = minecraft;
        this.textConverter = textConverter;
        this.canvases = canvases;
        this.symbols = symbols;
        this.colors = colors;
    }

    @Override
    public @NotNull UiView open(
            @NotNull ChatText title,
            @NotNull UiNode root,
            @NotNull UiHandler handler,
            @Nullable UiTheme theme
    ) {
        return show(title, root, handler, theme, null);
    }

    @Override
    public @NotNull UiView openPanel(
            @NotNull ChatText title,
            @NotNull UiNode root,
            @NotNull UiHandler handler,
            @Nullable UiTheme theme,
            @NotNull PanelPlace place
    ) {
        return show(title, root, handler, theme, place);
    }

    private UiView show(ChatText title, UiNode root, UiHandler handler, UiTheme theme, PanelPlace place) {
        UiNodeScreen screen = new UiNodeScreen(
                textConverter.apply(title), minecraft.gui.screen(), root, handler, theme == null ? colors : () -> theme,
                textConverter, canvases, symbols, place
        );
        minecraft.gui.setScreen(screen);
        return screen;
    }

}
