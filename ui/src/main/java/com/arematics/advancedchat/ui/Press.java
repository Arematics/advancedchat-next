package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.platform.NativeHandle;
import org.jetbrains.annotations.NotNull;

/**
 * A mouse button that goes down or moves while it is down.
 *
 * @param left   whether it is the main button
 * @param event  the event of the game, for {@link TextBox}
 */
public record Press(double x, double y, boolean left, boolean doubled, @NotNull NativeHandle event) {

}
