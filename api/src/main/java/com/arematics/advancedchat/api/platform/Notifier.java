package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;

/** Ways to point the player at something outside of the chat. Call only on the main thread. */
public interface Notifier {

    /** @param sound id such as "block.note_block.bell"; an unknown one stays silent */
    void playSound(@NotNull String sound);

    /** Replaces an earlier toast that is still visible. */
    void showToast(@NotNull ChatText title, @NotNull ChatText text);

    void showActionBar(@NotNull ChatText text);

    /** Reads the text aloud, even if the narrator of the game is turned off. */
    void narrate(@NotNull String text);

}
