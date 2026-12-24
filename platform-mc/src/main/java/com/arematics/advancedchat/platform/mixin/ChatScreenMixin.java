package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.InputAdapter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {

    @Shadow
    protected EditBox input;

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

    @Unique
    private @Nullable ChatOverlay advancedchat$overlay() {
        return ((ChatHook) Minecraft.getInstance().gui.hud.getChat()).advancedchat$overlay();
    }

    @Unique
    private @Nullable InputAdapter advancedchat$adapter() {
        return ((ChatHook) Minecraft.getInstance().gui.hud.getChat()).advancedchat$input();
    }

}
