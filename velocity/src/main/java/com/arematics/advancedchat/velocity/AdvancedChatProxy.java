package com.arematics.advancedchat.velocity;

import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** For other plugins, it is the instance of this plugin. Nothing happens for players without the mod. */
public interface AdvancedChatProxy {

    boolean hasMod(@NotNull Player player);

    /** @param chooser null to use the permissions again. Everybody online gets the new choice. */
    void setChooser(@Nullable ConfigChooser chooser);

    /** Chooses again, for example after a player has joined the team. */
    void refresh(@NotNull Player player);

}
