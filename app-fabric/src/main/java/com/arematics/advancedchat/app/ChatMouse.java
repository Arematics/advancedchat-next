package com.arematics.advancedchat.app;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Moves tabs and windows. Vanilla does not handle dragging in the chat, so there is nothing a mixin could hook into. */
class ChatMouse {

    private final Supplier<@Nullable AdvancedChat> chat;

    ChatMouse(@NotNull Supplier<@Nullable AdvancedChat> chat) {
        this.chat = chat;
    }

    void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            AdvancedChat current = chat.get();
            if (screen instanceof ChatScreen && current != null) follow(screen, current);
        });
    }

    private void follow(Screen screen, AdvancedChat current) {
        ScreenMouseEvents.allowMouseDrag(screen).register((ignored, event, byX, byY) ->
                !current.overlay().drag((int) event.x(), (int) event.y()));
        ScreenMouseEvents.allowMouseRelease(screen).register((ignored, event) ->
                !current.overlay().release((int) event.x(), (int) event.y()));
    }

}
