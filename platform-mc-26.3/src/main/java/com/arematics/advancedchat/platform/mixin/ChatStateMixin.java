package com.arematics.advancedchat.platform.mixin;

import com.arematics.advancedchat.platform.StateHook;
import net.minecraft.client.gui.components.ChatComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChatComponent.State.class)
public class ChatStateMixin implements StateHook {

    @Unique
    private @Nullable Runnable advancedchat$restore;

    @Override
    public void advancedchat$setRestore(@NotNull Runnable restore) {
        advancedchat$restore = restore;
    }

    @Override
    public @Nullable Runnable advancedchat$restore() {
        return advancedchat$restore;
    }

}
