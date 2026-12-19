package com.arematics.advancedchat.platform;

import java.util.List;
import java.util.stream.Stream;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.ChatComponent.ChatMethod;
import net.minecraft.client.gui.screens.ChatScreen;
import org.jetbrains.annotations.NotNull;

/** Opens the chat of the game in other ways than its own key does. */
public class ChatOpener {

    private final Minecraft minecraft;
    private List<KeyMapping> held = List.of();

    public ChatOpener(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    /** With what the player has sent last, ready to be changed. */
    public void openWithLastMessage() {
        minecraft.gui.openChatScreen(ChatMethod.MESSAGE);
        if (minecraft.gui.screen() instanceof ChatScreen chat) chat.moveInHistory(-1);
    }

    /** The player keeps doing what the movement keys say right now, until the chat is closed. */
    public void openMoving() {
        List<KeyMapping> down = movement().filter(KeyMapping::isDown).toList();
        minecraft.gui.openChatScreen(ChatMethod.MESSAGE);
        if (!(minecraft.gui.screen() instanceof ChatScreen)) return;

        held = down;
        held.forEach(key -> key.setDown(true));
    }

    /** Has to run before the player moves, since the game notices that the keys are released. */
    public void tick() {
        if (held.isEmpty()) return;
        if (minecraft.gui.screen() instanceof ChatScreen) {
            held.forEach(key -> key.setDown(true));
            return;
        }

        boolean playing = minecraft.gui.screen() == null;
        held.forEach(key -> key.setDown(playing && isPressed(key)));
        held = List.of();
    }

    private Stream<KeyMapping> movement() {
        Options options = minecraft.options;
        Stream<KeyMapping> keys = Stream.of(
                options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump
        );
        // With this option every press would switch between sneaking and standing
        return options.toggleCrouch().get() ? keys : Stream.concat(keys, Stream.of(options.keyShift));
    }

    private boolean isPressed(KeyMapping key) {
        InputConstants.Key bound = InputConstants.getKey(key.saveString());
        return bound.getType() == InputConstants.Type.KEYBOARD && InputConstants.isKeyDown(bound.getValue());
    }

}
