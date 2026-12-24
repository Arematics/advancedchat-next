package com.arematics.advancedchat.platform.ui;

import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.Nullable;

/** Something the player did, on its way through the user interface to a text input. */
record NativeEvent(@Nullable Object event) implements NativeHandle {

}
