package com.arematics.advancedchat.platform.mixin;

import java.util.concurrent.CompletableFuture;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.InputAdapter;
import com.arematics.advancedchat.platform.InputEntry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private EditBox input;

    @Shadow
    @Final
    private boolean commandsOnly;

    @Shadow
    private boolean allowSuggestions;

    @Shadow
    private boolean keepSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean immediateNarration);

    // Only reached for ordinary messages, commands take another way
    @WrapOperation(
            method = "updateCommandInfo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/SharedSuggestionProvider;suggest(Ljava/lang/Iterable;Lcom/mojang/brigadier/suggestion/SuggestionsBuilder;)Ljava/util/concurrent/CompletableFuture;"
            )
    )
    private CompletableFuture<Suggestions> advancedchat$suggest(
            Iterable<String> names,
            SuggestionsBuilder builder,
            Operation<CompletableFuture<Suggestions>> original
    ) {
        InputAdapter adapter = advancedchat$adapter();
        if (adapter == null) return original.call(names, builder);
        return adapter.suggest(input, () -> original.call(names, builder));
    }

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void advancedchat$openList(CallbackInfo info) {
        if (commandsOnly || keepSuggestions || !allowSuggestions || !minecraft.options.autoSuggestions().get()) return;

        InputAdapter adapter = advancedchat$adapter();
        if (adapter != null && adapter.opensList(input)) showSuggestions(false);
    }

    @WrapOperation(
            method = "showSuggestions",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/suggestion/Suggestion;getText()Ljava/lang/String;",
                    remap = false
            )
    )
    private String advancedchat$measureLabel(Suggestion suggestion, Operation<String> original) {
        return InputEntry.labelOf(suggestion, original.call(suggestion));
    }

    @Unique
    private @Nullable InputAdapter advancedchat$adapter() {
        return ((ChatHook) minecraft.gui.hud.getChat()).advancedchat$input();
    }

}
