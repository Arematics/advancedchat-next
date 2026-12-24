package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.platform.mixin.ScreenInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.NotNull;

public class MinecraftActions implements ClientActions {

    private final Minecraft minecraft;

    public MinecraftActions(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public void sendChat(@NotNull String message) {
        if (message.length() > MAX_CHAT_LENGTH) {
            throw new IllegalArgumentException("Message has " + message.length() + " characters");
        }
        LocalPlayer player = minecraft.player;
        if (player == null) return;

        player.connection.sendChat(message);
    }

    @Override
    public void sendCommand(@NotNull String command) {
        LocalPlayer player = minecraft.player;
        if (player == null) return;

        player.connection.sendCommand(command);
    }

    @Override
    public void copyToClipboard(@NotNull String text) {
        minecraft.keyboardHandler.setClipboard(text);
    }

    @Override
    public @NotNull String clipboard() {
        return minecraft.keyboardHandler.getClipboard();
    }

    @Override
    public void performClick(@NotNull NativeHandle handle) {
        if (minecraft.player == null) return;
        if (!(handle instanceof NativeStyle(Style style))) return;

        ClickEvent event = style.getClickEvent();
        if (event == null) return;

        ScreenInvoker.advancedchat$handleClick(event, minecraft, minecraft.gui.screen());
    }

}
