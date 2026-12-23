package com.arematics.advancedchat.api.platform;

import java.util.Collection;
import com.arematics.advancedchat.api.message.Sender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** What the client knows about the players of the current server. Call only on the main thread. */
public interface Players {

    /** @return the name of the player at this computer */
    @NotNull String ownName();

    /** @return the player in the player list with exactly this name, or null */
    @Nullable Sender online(@NotNull String name);

    /** @return the names of everyone in the player list */
    @NotNull Collection<String> names();

    /** @return the player a text belongs to, such as a name that starts a private message when clicked, or null */
    @Nullable Sender linked(@NotNull NativeHandle handle);

}
