package com.arematics.advancedchat.gametest.mixin;

import com.mojang.renderpearl.backend.opengl.GlBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({GlBackend.class, VulkanBackend.class})
public class HiddenWindowMixin {

    // The tests must not disturb whoever is using the computer
    @ModifyVariable(method = "createWindow", at = @At("HEAD"), argsOnly = true)
    private long advancedchat$hide(long flags) {
        return flags | SDLVideo.SDL_WINDOW_HIDDEN;
    }

}
