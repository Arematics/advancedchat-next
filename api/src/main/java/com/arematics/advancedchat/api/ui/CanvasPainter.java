package com.arematics.advancedchat.api.ui;

import com.arematics.advancedchat.api.platform.Canvas;
import org.jetbrains.annotations.NotNull;

/** Draws the content of a {@link UiNode.Drawing}. The canvas starts at its upper left corner. */
@FunctionalInterface
public interface CanvasPainter {

    void paint(@NotNull Canvas canvas, int width, int height);

}
