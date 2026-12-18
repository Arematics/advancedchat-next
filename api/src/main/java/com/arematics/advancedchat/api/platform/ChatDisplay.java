package com.arematics.advancedchat.api.platform;

import java.util.Set;
import com.arematics.advancedchat.api.message.MessageSource;
import org.jetbrains.annotations.NotNull;

/** The chat the platform adapter shows instead of the vanilla one. Always called on the main thread. */
public interface ChatDisplay {

    /** The origin of the canvas is the upper left corner of the screen. */
    void draw(@NotNull Canvas canvas, @NotNull ChatFrame frame);

    /** @param lines positive to see older messages */
    void scroll(int lines);

    void scrollToEnd();

    /** Follows the chat visibility the player has chosen in the game. */
    void showOnly(@NotNull Set<MessageSource> sources);

    /**
     * A mouse button went down while the chat is open.
     *
     * @param primary true for the left button, false for the right one
     * @return whether the click is used up, so it must not reach the text below
     */
    boolean press(int x, int y, boolean primary);

    /** @return whether something is being dragged */
    boolean drag(int x, int y);

    /** @return whether something was dragged */
    boolean release(int x, int y);

    /** @return what the input should contain, for example the start of a private message in a tab for one player */
    @NotNull String startInput(@NotNull String input);

}
