package com.arematics.advancedchat.platform.mixin;

import java.util.concurrent.CompletableFuture;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.InputAdapter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.class)
public class ChatSuggestionsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private EditBox input;

    @WrapOperation(
            method = "updateCommandInfo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/suggestions/SuggestionContext;suggest(Ljava/lang/Iterable;Lcom/mojang/brigadier/suggestion/SuggestionsBuilder;)Ljava/util/concurrent/CompletableFuture;"
            )
    )
    private CompletableFuture<Suggestions> advancedchat$suggest(
            Iterable<String> names,
            SuggestionsBuilder builder,
            Operation<CompletableFuture<Suggestions>> original
    ) {
        InputAdapter adapter = ((ChatHook) minecraft.gui.hud.getChat()).advancedchat$input();
        if (adapter == null) return original.call(names, builder);
        return adapter.suggest(input, () -> original.call(names, builder));
    }

}
