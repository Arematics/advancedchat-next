package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class OwoUiScreens implements UiScreens {

    private final Minecraft minecraft;
    private final Function<ChatText, Component> textConverter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;

    /** The converters are passed in, so this module does not depend on one platform version. */
    public OwoUiScreens(
            @NotNull Minecraft minecraft,
            @NotNull Function<ChatText, Component> textConverter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases
    ) {
        this.minecraft = minecraft;
        this.textConverter = textConverter;
        this.canvases = canvases;
    }

    @Override
    public @NotNull UiView open(@NotNull ChatText title, @NotNull UiNode root, @NotNull UiHandler handler) {
        UiNodeScreen screen = new UiNodeScreen(
                textConverter.apply(title), minecraft.gui.screen(), root, handler, textConverter, canvases
        );
        minecraft.gui.setScreen(screen);
        return screen;
    }

}
