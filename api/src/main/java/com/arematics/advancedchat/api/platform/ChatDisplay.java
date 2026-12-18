package com.arematics.advancedchat.api.platform;

import java.util.Set;
import com.arematics.advancedchat.api.message.MessageSource;
import org.jetbrains.annotations.NotNull;

/** The chat the platform adapter shows instead of the vanilla one. Always called on the main thread. */
public interface ChatDisplay {

    void draw(@NotNull Canvas canvas, @NotNull ChatArea area);

    /** @param lines positive to see older messages */
    void scroll(int lines);

    void scrollToEnd();

    /** Follows the chat visibility the player has chosen in the game. */
    void showOnly(@NotNull Set<MessageSource> sources);

}
