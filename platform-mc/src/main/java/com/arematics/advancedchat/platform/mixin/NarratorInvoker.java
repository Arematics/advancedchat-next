package com.arematics.advancedchat.platform.mixin;

import net.minecraft.client.GameNarrator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameNarrator.class)
public interface NarratorInvoker {

    /** The public methods stay silent while the narrator is turned off in the options. */
    @Invoker("narrateMessage")
    void advancedchat$narrate(String message, boolean interrupt);

}
