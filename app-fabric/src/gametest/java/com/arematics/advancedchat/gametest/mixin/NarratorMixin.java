package com.arematics.advancedchat.gametest.mixin;

import com.arematics.advancedchat.gametest.Noises;
import net.minecraft.client.GameNarrator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameNarrator.class)
public class NarratorMixin {

    @Inject(method = "narrateMessage", at = @At("HEAD"), cancellable = true)
    private void advancedchat$stayQuiet(String message, boolean interrupt, CallbackInfo info) {
        Noises.add("voice " + message);
        info.cancel();
    }

    // Not every computer has a voice installed
    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void advancedchat$pretendVoice(CallbackInfoReturnable<Boolean> info) {
        info.setReturnValue(true);
    }

}
