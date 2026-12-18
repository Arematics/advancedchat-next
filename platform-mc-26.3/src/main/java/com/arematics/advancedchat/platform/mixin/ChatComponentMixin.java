package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.ChatFeed;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.TextConverter;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class ChatComponentMixin implements ChatHook {

    @Unique
    private @Nullable MessageReader advancedchat$reader;

    @Unique
    private @Nullable Sender advancedchat$sender;

    @Override
    public void advancedchat$connect(@NotNull ChatFeed feed, @NotNull TextConverter converter) {
        advancedchat$reader = new MessageReader(feed, converter);
    }

    @Override
    public void advancedchat$runWithSender(@NotNull Sender sender, @NotNull Runnable task) {
        advancedchat$sender = sender;
        try {
            task.run();
        } finally {
            advancedchat$sender = null;
        }
    }

    // Logging happens right after the visibility filter, so hidden messages are not reported
    @Inject(
            method = "addMessage",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ChatComponent;logChatMessage(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"
            )
    )
    private void advancedchat$onMessage(CallbackInfo info, @Local GuiMessage message) {
        if (advancedchat$reader == null) return;
        advancedchat$reader.received(message, advancedchat$sender);
    }

    @Inject(method = "deleteMessage", at = @At("HEAD"))
    private void advancedchat$onDelete(MessageSignature signature, CallbackInfo info) {
        if (advancedchat$reader == null) return;
        advancedchat$reader.deleted(signature);
    }

    @Inject(method = "clearMessages", at = @At("TAIL"))
    private void advancedchat$onClear(boolean history, CallbackInfo info) {
        if (advancedchat$reader == null) return;
        advancedchat$reader.cleared();
    }

}
