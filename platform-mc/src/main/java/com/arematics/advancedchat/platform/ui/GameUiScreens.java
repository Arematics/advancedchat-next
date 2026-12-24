package com.arematics.advancedchat.platform.ui;

import java.util.function.Function;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.platform.TextConverter;
import com.arematics.advancedchat.ui.screen.NodeView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GameUiScreens implements UiScreens {

    private final Minecraft minecraft;
    private final TextConverter converter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private final Symbols symbols;
    private final ClientActions actions;
    private final Supplier<UiTheme> colors;

    /** @param colors look of all screens that do not bring their own */
    public GameUiScreens(
            @NotNull Minecraft minecraft,
            @NotNull TextConverter converter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases,
            @NotNull Symbols symbols,
            @NotNull ClientActions actions,
            @NotNull Supplier<UiTheme> colors
    ) {
        this.minecraft = minecraft;
        this.converter = converter;
        this.canvases = canvases;
        this.symbols = symbols;
        this.actions = actions;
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
        Screen parent = minecraft.gui.screen();
        NodeView view = new NodeView(
                new GameUiPlatform(minecraft, converter, symbols, actions), symbols, title, root, handler,
                theme == null ? colors : () -> theme, place, () -> minecraft.gui.setScreen(parent)
        );
        minecraft.gui.setScreen(new NodeScreen(converter.toComponent(title), view, canvases, handler::onClose));
        return view;
    }

}
