package com.arematics.advancedchat.ui;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import org.jetbrains.annotations.NotNull;

/**
 * What an {@link Element} needs to draw itself.
 *
 * @param ticks time since the last frame
 * @param clip  the area that can be seen at the moment
 */
public record Frame(@NotNull Canvas canvas, int mouseX, int mouseY, float ticks, @NotNull Clip clip) {

    /** Draws something of which only the part inside the given area can be seen. */
    public void inside(int x, int y, int width, int height, @NotNull Consumer<Frame> drawing) {
        Clip smaller = clip.and(new Clip(x, y, x + width, y + height));
        canvas.clipped(x, y, width, height, () -> drawing.accept(
                new Frame(canvas, mouseX, mouseY, ticks, smaller)
        ));
    }

    boolean shows(@NotNull Element element) {
        return element.x() < clip.right && element.right() >= clip.left
                && element.y() < clip.bottom && element.bottom() >= clip.top;
    }

    public record Clip(int left, int top, int right, int bottom) {

        private Clip and(Clip other) {
            return new Clip(
                    Math.max(left, other.left), Math.max(top, other.top),
                    Math.min(right, other.right), Math.min(bottom, other.bottom)
            );
        }

    }

}
