package com.arematics.advancedchat.gametest.mixin;

import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.backend.opengl.GlBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PreferredGraphicsApi.class)
public class GraphicsApiMixin {

    // The test API resets options.txt, and Minecraft silently falls back to the other backend
    @Inject(method = "getBackendsToTry", at = @At("HEAD"), cancellable = true)
    private void advancedchat$forceBackend(CallbackInfoReturnable<GpuBackend[]> info) {
        boolean vulkan = "vulkan".equals(System.getProperty("advancedchat.test.backend"));
        info.setReturnValue(new GpuBackend[] {vulkan ? new VulkanBackend() : new GlBackend()});
    }

}
