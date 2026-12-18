package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.InputCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {

    @Shadow
    protected EditBox input;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void advancedchat$drawCounter(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo info) {
        InputCounter.draw(graphics, Minecraft.getInstance().font, input.getValue().length());
    }

}
