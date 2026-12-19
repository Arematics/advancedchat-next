package com.arematics.advancedchat.paper;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * For other plugins, available from the services manager of Bukkit. Only call it on the main thread. Nothing happens for
 * players without the mod.
 */
public interface AdvancedChatService {

    boolean hasMod(@NotNull Player player);

    /** @param chooser null to use the permissions again. Everybody online gets the new choice. */
    void setChooser(@Nullable ConfigChooser chooser);

    /** Chooses again, for example after a player has joined the team. */
    void refresh(@NotNull Player player);

}
