package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.message.Sender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Added to the vanilla chat by a mixin. Methods are prefixed so they cannot clash with those of other mods. */
public interface ChatHook {

    void advancedchat$connect(@NotNull MessageReader reader, @NotNull ChatOverlay overlay, @NotNull InputAdapter input);

    /** @return null until the mod is connected */
    @Nullable ChatOverlay advancedchat$overlay();

    /** @return null until the mod is connected */
    @Nullable InputAdapter advancedchat$input();

    /** Vanilla forgets who wrote a message before it reaches the chat, so it is announced here. */
    void advancedchat$runWithSender(@NotNull Sender sender, @NotNull Runnable task);

}
