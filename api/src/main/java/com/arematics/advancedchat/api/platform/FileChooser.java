package com.arematics.advancedchat.api.platform;

import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Lets the player choose a file on the computer. Call only on the main thread. */
@FunctionalInterface
public interface FileChooser {

    /**
     * Opens the window of the operating system to choose a JSON file. The game continues meanwhile. Does nothing if the
     * window is open already.
     *
     * @param maxBytes larger files are not read
     * @param onChosen gets the content on the main thread, or null if the file cannot be read. It is not called if the
     *                 player chooses nothing.
     */
    void chooseJson(int maxBytes, @NotNull Consumer<@Nullable String> onChosen);

}
