package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.ui.CanvasPainter;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;

class DrawingComponent extends BaseUIComponent {

    private final CanvasPainter painter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;

    DrawingComponent(@NotNull CanvasPainter painter, @NotNull Function<GuiGraphicsExtractor, Canvas> canvases) {
        this.painter = painter;
        this.canvases = canvases;
    }

    @Override
    public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        try {
            painter.paint(canvases.apply(graphics), width, height);
        } finally {
            graphics.pose().popMatrix();
        }
    }

}
