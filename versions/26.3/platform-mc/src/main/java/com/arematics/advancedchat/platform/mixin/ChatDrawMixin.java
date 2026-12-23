package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class ChatDrawMixin {

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void advancedchat$draw(
            GuiGraphicsExtractor graphics,
            Font font,
            int ticks,
            int mouseX,
            int mouseY,
            ChatComponent.DisplayMode mode,
            boolean insertions,
            CallbackInfo info
    ) {
        ChatOverlay overlay = ((ChatHook) this).advancedchat$overlay();
        if (overlay == null) return;
        if (overlay.draw(graphics, font, mouseX, mouseY, mode, insertions)) info.cancel();
    }

}
