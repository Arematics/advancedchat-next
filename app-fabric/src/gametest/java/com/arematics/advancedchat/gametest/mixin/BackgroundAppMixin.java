package com.arematics.advancedchat.gametest.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.TimeSource;
import org.lwjgl.sdl.SDLHints;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderSystem.class)
public class BackgroundAppMixin {

    // Even without a visible window macOS would bring the game to the front and take the keyboard
    @Inject(method = "initBackendSystem", at = @At("HEAD"))
    private static void advancedchat$stayInBackground(CallbackInfoReturnable<TimeSource.NanoTimeSource> info) {
        SDLHints.SDL_SetHint(SDLHints.SDL_HINT_MAC_BACKGROUND_APP, "1");
    }

}
