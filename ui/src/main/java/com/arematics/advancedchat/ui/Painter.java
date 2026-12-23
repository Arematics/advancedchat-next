package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.platform.Canvas;
import org.jetbrains.annotations.NotNull;

/** Draws what is behind the children of a {@link Container}. */
@FunctionalInterface
public interface Painter {

    void paint(@NotNull Canvas canvas, int x, int y, int width, int height);

}
