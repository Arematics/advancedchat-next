package com.arematics.advancedchat.paper;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Decides which configuration a player gets, instead of the permissions in the config.yml. */
public interface ConfigChooser {

    /** @return name of a file in the folder "configs", or null for none. Called on the main thread. */
    @Nullable String choose(@NotNull Player player);

}
