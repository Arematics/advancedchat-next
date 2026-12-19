package com.arematics.advancedchat.velocity;

import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Decides which configuration a player gets, instead of the permissions in the config.yml. */
public interface ConfigChooser {

    /** @return name of a file in the folder "configs", or null for none. Can be called on any thread. */
    @Nullable String choose(@NotNull Player player);

}
