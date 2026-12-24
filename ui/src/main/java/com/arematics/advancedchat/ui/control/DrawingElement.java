package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.api.ui.CanvasPainter;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

public class DrawingElement extends Element {

    private final CanvasPainter painter;

    public DrawingElement(@NotNull CanvasPainter painter, @NotNull Length wide, @NotNull Length tall) {
        super(wide, tall);
        this.painter = painter;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        frame.canvas().layer(x(), y(), 1, false, canvas -> painter.paint(canvas, width(), height()));
    }

}
