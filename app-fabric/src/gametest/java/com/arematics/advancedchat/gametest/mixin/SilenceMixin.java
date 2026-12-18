package com.arematics.advancedchat.gametest.mixin;

import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public class SilenceMixin {

    // Minecraft plays nothing without its sound library, and no sound device is opened
    @Inject(method = "loadLibrary", at = @At("HEAD"), cancellable = true)
    private void advancedchat$stayQuiet(CallbackInfo info) {
        info.cancel();
    }

}
