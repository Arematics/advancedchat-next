package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.ui.NodeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Blurs the background of our screens evenly and independent of the accessibility options. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Unique
    private static final Identifier advancedchat$BLUR =
            Identifier.fromNamespaceAndPath("advancedchat-next", "blur");

    @ModifyArg(
            method = "processBlurEffect",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"
            )
    )
    private Identifier advancedchat$chooseBlur(Identifier vanilla) {
        boolean isOurs = Minecraft.getInstance().gui.screen() instanceof NodeScreen screen && screen.blursBackground();
        return isOurs ? advancedchat$BLUR : vanilla;
    }

}
