package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.InputAdapter;
import com.arematics.advancedchat.platform.InputCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {

    @Shadow
    protected EditBox input;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void advancedchat$drawCounter(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo info) {
        InputCounter.draw(graphics, Minecraft.getInstance().font, input.getValue().length());
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void advancedchat$onOpen(CallbackInfo info) {
        ChatOverlay overlay = advancedchat$overlay();
        if (overlay != null) overlay.startInput(input);

        InputAdapter adapter = advancedchat$adapter();
        if (adapter != null) adapter.decorate(input);
    }

    @Inject(method = "onEdited", at = @At("TAIL"))
    private void advancedchat$onEdited(String value, CallbackInfo info) {
        InputAdapter adapter = advancedchat$adapter();
        if (adapter != null) adapter.complete(input);
    }

    // Command suggestions are drawn in front, so they get the click first
    @Inject(
            method = "mouseClicked",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I", ordinal = 0),
            cancellable = true
    )
    private void advancedchat$onClick(
            MouseButtonEvent event,
            boolean doubled,
            CallbackInfoReturnable<Boolean> info
    ) {
        ChatOverlay overlay = advancedchat$overlay();
        if (overlay == null) return;
        if (overlay.press((int) event.x(), (int) event.y(), event.button(), input)) info.setReturnValue(true);
    }

    @Unique
    private @Nullable ChatOverlay advancedchat$overlay() {
        return ((ChatHook) Minecraft.getInstance().gui.hud.getChat()).advancedchat$overlay();
    }

    @Unique
    private @Nullable InputAdapter advancedchat$adapter() {
        return ((ChatHook) Minecraft.getInstance().gui.hud.getChat()).advancedchat$input();
    }

}
