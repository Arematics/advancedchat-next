package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.NativeHandle;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.NotNull;

/** The parts of a style the text model does not know: click, hover, insertion, font and shadow. */
record NativeStyle(@NotNull Style style) implements NativeHandle {

}
