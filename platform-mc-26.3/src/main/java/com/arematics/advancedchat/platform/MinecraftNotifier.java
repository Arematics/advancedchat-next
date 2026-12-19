package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.platform.mixin.NarratorInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;

public class MinecraftNotifier implements Notifier {

    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

    private final Minecraft minecraft;
    private final TextConverter converter;

    public MinecraftNotifier(@NotNull Minecraft minecraft, @NotNull TextConverter converter) {
        this.minecraft = minecraft;
        this.converter = converter;
    }

    @Override
    public void playSound(@NotNull String sound) {
        Identifier id = Identifier.tryParse(sound);
        if (id == null) return;

        SoundEvent event = SoundEvent.createVariableRangeEvent(id);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, 1));
    }

    @Override
    public void showToast(@NotNull ChatText title, @NotNull ChatText text) {
        SystemToast.addOrUpdate(
                minecraft.gui.toastManager(), TOAST, converter.toComponent(title), converter.toComponent(text)
        );
    }

    @Override
    public void showActionBar(@NotNull ChatText text) {
        minecraft.gui.hud.setOverlayMessage(converter.toComponent(text), false);
    }

    @Override
    public void narrate(@NotNull String text) {
        if (text.isBlank() || !minecraft.getNarrator().isActive()) return;

        ((NarratorInvoker) minecraft.getNarrator()).advancedchat$narrate(text, false);
    }

}
