package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.platform.ChatHook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatListener.class)
public class ChatListenerMixin {

    @WrapOperation(
            method = "showMessageToPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"
            )
    )
    private void advancedchat$announceSender(
            ChatComponent chat,
            Component message,
            MessageSignature signature,
            GuiMessageTag tag,
            Operation<Void> original,
            @Local(argsOnly = true) GameProfile profile
    ) {
        Sender sender = new Sender(profile.id(), profile.name());
        ((ChatHook) chat).advancedchat$runWithSender(sender, () -> original.call(chat, message, signature, tag));
    }

}
