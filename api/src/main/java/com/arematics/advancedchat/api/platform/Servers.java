package com.arematics.advancedchat.api.platform;

import java.util.List;
import com.arematics.advancedchat.api.ui.Picture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The servers the player has saved in the game. Call only on the main thread. */
@FunctionalInterface
public interface Servers {

    /** @return in the order of the player. It is read again every time, so it should not be asked for every frame. */
    @NotNull List<Server> list();

    /**
     * @param name    chosen by the player
     * @param address as it is known while the player is on this server
     * @param icon    null if it is unknown
     */
    record Server(@NotNull String name, @NotNull String address, @Nullable Picture icon) {

    }

}
