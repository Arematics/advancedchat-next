package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.NativeHandle;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.NotNull;

record NativeSignature(@NotNull MessageSignature signature) implements NativeHandle {

}
