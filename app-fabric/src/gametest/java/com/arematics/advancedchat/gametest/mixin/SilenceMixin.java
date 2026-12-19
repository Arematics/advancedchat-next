package com.arematics.advancedchat.gametest.mixin;

import com.arematics.advancedchat.gametest.Noises;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public class SilenceMixin {

    // Minecraft plays nothing without its sound library, and no sound device is opened
    @Inject(method = "loadLibrary", at = @At("HEAD"), cancellable = true)
    private void advancedchat$stayQuiet(CallbackInfo info) {
        info.cancel();
    }

    @Inject(method = "play", at = @At("HEAD"))
    private void advancedchat$record(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> info) {
        Noises.add("sound " + sound.getIdentifier().getPath());
    }

}
