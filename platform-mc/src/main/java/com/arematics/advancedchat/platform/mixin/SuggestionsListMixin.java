package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.InputEntry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.Suggestion;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.SuggestionsList.class)
public class SuggestionsListMixin {

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/suggestion/Suggestion;getText()Ljava/lang/String;",
                    remap = false
            )
    )
    private String advancedchat$drawLabel(Suggestion suggestion, Operation<String> original) {
        return InputEntry.labelOf(suggestion, original.call(suggestion));
    }

}
