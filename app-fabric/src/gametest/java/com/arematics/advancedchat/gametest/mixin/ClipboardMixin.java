package com.arematics.advancedchat.gametest.mixin;

import com.mojang.blaze3d.platform.ClipboardManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The clipboard of the desktop belongs to whoever is using the computer. */
@Mixin(ClipboardManager.class)
public class ClipboardMixin {

    @Unique
    private String advancedchat$content = "";

    @Inject(method = "getClipboard", at = @At("HEAD"), cancellable = true)
    private void advancedchat$get(CallbackInfoReturnable<String> info) {
        info.setReturnValue(advancedchat$content);
    }

    @Inject(method = "setClipboard", at = @At("HEAD"), cancellable = true)
    private void advancedchat$set(String content, CallbackInfo info) {
        advancedchat$content = content;
        info.cancel();
    }

}
