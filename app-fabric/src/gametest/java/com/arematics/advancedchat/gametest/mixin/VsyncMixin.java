package com.arematics.advancedchat.gametest.mixin;

import com.mojang.renderpearl.api.device.GpuSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GpuSurface.PresentMode.class)
public class VsyncMixin {

    @ModifyVariable(method = "getSupportedVsyncMode", at = @At("HEAD"), argsOnly = true)
    private static boolean advancedchat$disableVsync(boolean vsync) {
        return false;
    }

}
