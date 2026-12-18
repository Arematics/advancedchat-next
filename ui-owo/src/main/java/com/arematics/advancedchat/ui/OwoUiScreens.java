package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class OwoUiScreens implements UiScreens {

    private final Minecraft minecraft;
    private final Function<ChatText, Component> textConverter;

    /** @param textConverter passed in, so this module does not depend on one platform version */
    public OwoUiScreens(@NotNull Minecraft minecraft, @NotNull Function<ChatText, Component> textConverter) {
        this.minecraft = minecraft;
        this.textConverter = textConverter;
    }

    @Override
    public void open(@NotNull ChatText title, @NotNull UiNode root, @NotNull UiHandler handler) {
        minecraft.gui.setScreen(new UiNodeScreen(textConverter.apply(title), root, handler, textConverter));
    }

}
