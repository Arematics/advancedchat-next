package com.arematics.advancedchat.platform.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Screen.class)
public interface ScreenInvoker {

    @Invoker("defaultHandleGameClickEvent")
    static void advancedchat$handleClick(ClickEvent event, Minecraft minecraft, Screen activeScreen) {
        throw new AssertionError("Replaced by mixin");
    }

}
