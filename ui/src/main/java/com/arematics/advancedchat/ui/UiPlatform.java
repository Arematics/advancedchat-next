package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;

/** Everything the user interface needs from the game. The rest of it is the same in every Minecraft version. */
public interface UiPlatform {

    @NotNull TextFont font();

    /** @return pixels of the screen for each GUI pixel */
    int pixelScale();

    long millis();

    void playClick();

    @NotNull TextBox createTextBox(@NotNull TextBox.Setup setup);

    /** Shows a tooltip like the ones of the game, above everything else. */
    void showTooltip(@NotNull Canvas canvas, @NotNull ChatText text, int mouseX, int mouseY);

    /** @return whether the text has something to say about itself and does so now */
    boolean explain(@NotNull Canvas canvas, @NotNull TextStyle style, int mouseX, int mouseY);

    /** Follows a link or something similar in a text, if there is one. */
    boolean click(@NotNull TextStyle style);

}
