package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.NativeHandle;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import org.jetbrains.annotations.NotNull;

record NativeIndicator(@NotNull GuiMessageTag tag) implements NativeHandle {

}
