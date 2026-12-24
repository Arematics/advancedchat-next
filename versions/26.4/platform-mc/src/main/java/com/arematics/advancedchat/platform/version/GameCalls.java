package com.arematics.advancedchat.platform.version;

import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;

/** What has another name or other parameters in another version of Minecraft. Every version brings its own one. */
public final class GameCalls {

    private GameCalls() {
    }

    public static void playSound(@NotNull Minecraft minecraft, @NotNull SoundEvent sound) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound)));
    }

    public static void visit(@NotNull FormattedText text, @NotNull BiConsumer<Style, String> visitor) {
        text.visitWithoutResult((style, content) -> {
            visitor.accept(style, content);
            return Optional.empty();
        }, Style.EMPTY);
    }

    public static boolean isRestricted(@NotNull DisplayMode mode) {
        return mode.restrictedPrompt != null;
    }

    public static void draw(@NotNull EditBox box, @NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        box.extractRenderState(graphics);
    }

    /** Lets a focused input take text, also if the player came to it with the keyboard. */
    public static void startEditing(@NotNull EditBox box) {
        box.setCanChangeValue(true);
    }

}
