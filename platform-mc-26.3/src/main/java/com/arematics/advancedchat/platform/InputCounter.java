package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.ClientActions;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;

/** Minecraft cuts long input without a word, so the player sees the limit coming. */
public final class InputCounter {

    private static final int SHOWN_FROM = 200;
    private static final int INPUT_HEIGHT = 14;
    private static final int BACKGROUND = 0xA0000000;
    private static final int NORMAL = 0xFFAAAAAA;
    private static final int FULL = 0xFFFF5555;

    private InputCounter() {
    }

    public static void draw(@NotNull GuiGraphicsExtractor graphics, @NotNull Font font, int length) {
        if (length < SHOWN_FROM) return;

        String text = length + "/" + ClientActions.MAX_CHAT_LENGTH;
        int right = graphics.guiWidth() - 4;
        int left = right - font.width(text);
        int top = graphics.guiHeight() - INPUT_HEIGHT - font.lineHeight - 2;
        graphics.fill(left - 2, top - 1, right + 2, top + font.lineHeight, BACKGROUND);
        graphics.text(font, text, left, top, length >= ClientActions.MAX_CHAT_LENGTH ? FULL : NORMAL);
    }

}
