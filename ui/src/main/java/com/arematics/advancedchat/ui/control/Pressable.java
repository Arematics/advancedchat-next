package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.KeyPress;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.UiPlatform;
import org.jetbrains.annotations.NotNull;

/** Something the player can press with the mouse, or with enter and space while it has the focus. */
abstract class Pressable extends Element {

    private final UiPlatform platform;

    Pressable(@NotNull UiPlatform platform, @NotNull Length wide, @NotNull Length tall) {
        super(wide, tall);
        this.platform = platform;
    }

    abstract void onPress();

    @Override
    protected final boolean press(@NotNull Press press) {
        if (!press.left()) return false;

        platform.playClick();
        onPress();
        return true;
    }

    @Override
    protected final boolean key(@NotNull KeyPress press) {
        if (press.key() != KeyPress.Key.SELECT) return false;

        platform.playClick();
        onPress();
        return true;
    }

    @Override
    protected final boolean canFocus() {
        return true;
    }

}
