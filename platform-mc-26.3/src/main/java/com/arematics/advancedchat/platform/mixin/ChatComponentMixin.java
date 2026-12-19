package com.arematics.advancedchat.platform.mixin;

import java.util.function.Predicate;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.platform.ChatHook;
import com.arematics.advancedchat.platform.ChatOverlay;
import com.arematics.advancedchat.platform.InputAdapter;
import com.arematics.advancedchat.platform.MessageReader;
import com.arematics.advancedchat.platform.StateHook;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatComponent.class)
public class ChatComponentMixin implements ChatHook {

    @Unique
    private @Nullable MessageReader advancedchat$reader;

    @Unique
    private @Nullable Sender advancedchat$sender;

    @Unique
    private @Nullable ChatOverlay advancedchat$overlay;

    @Unique
    private @Nullable InputAdapter advancedchat$input;

    @Shadow
    private Predicate<GuiMessage> visibleMessageFilter;

    @Override
    public void advancedchat$connect(
            @NotNull MessageReader reader,
            @NotNull ChatOverlay overlay,
            @NotNull InputAdapter input
    ) {
        advancedchat$reader = reader;
        advancedchat$input = input;
        advancedchat$overlay = overlay;
        overlay.showOnly(visibleMessageFilter);
    }

    @Override
    public @Nullable ChatOverlay advancedchat$overlay() {
        return advancedchat$overlay;
    }

    @Override
    public @Nullable InputAdapter advancedchat$input() {
        return advancedchat$input;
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
    private void advancedchat$onClear(boolean leaving, CallbackInfo info) {
        if (advancedchat$reader == null) return;
        advancedchat$reader.cleared(leaving);
    }

    @Inject(method = "storeState", at = @At("RETURN"))
    private void advancedchat$onStore(CallbackInfoReturnable<ChatComponent.State> info) {
        if (advancedchat$reader == null) return;
        ((StateHook) info.getReturnValue()).advancedchat$setRestore(advancedchat$reader.preserve());
    }

    @Inject(method = "restoreState", at = @At("TAIL"))
    private void advancedchat$onRestore(ChatComponent.State state, CallbackInfo info) {
        Runnable restore = ((StateHook) state).advancedchat$restore();
        if (restore != null) restore.run();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void advancedchat$draw(
            GuiGraphicsExtractor graphics,
            Font font,
            int ticks,
            int mouseX,
            int mouseY,
            ChatComponent.DisplayMode mode,
            boolean insertions,
            CallbackInfo info
    ) {
        if (advancedchat$overlay == null) return;
        if (advancedchat$overlay.draw(graphics, font, mouseX, mouseY, mode, insertions)) info.cancel();
    }

    @Inject(method = "captureClickableText", at = @At("HEAD"), cancellable = true)
    private void advancedchat$findClickableText(
            ActiveTextCollector texts,
            int screenHeight,
            int ticks,
            ChatComponent.DisplayMode mode,
            CallbackInfo info
    ) {
        if (advancedchat$overlay == null) return;
        if (advancedchat$overlay.findClickableText(texts, screenHeight, mode)) info.cancel();
    }

    @Inject(method = "scrollChat", at = @At("HEAD"), cancellable = true)
    private void advancedchat$scroll(int lines, CallbackInfo info) {
        if (advancedchat$overlay != null && advancedchat$overlay.scroll(lines)) info.cancel();
    }

    @Inject(method = "resetChatScroll", at = @At("HEAD"))
    private void advancedchat$scrollToEnd(CallbackInfo info) {
        if (advancedchat$overlay != null) advancedchat$overlay.scrollToEnd();
    }

    @Inject(method = "setVisibleMessageFilter", at = @At("TAIL"))
    private void advancedchat$onFilter(Predicate<GuiMessage> filter, CallbackInfo info) {
        if (advancedchat$overlay != null) advancedchat$overlay.showOnly(filter);
    }

}
