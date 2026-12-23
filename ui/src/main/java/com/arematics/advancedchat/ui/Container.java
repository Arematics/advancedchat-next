package com.arematics.advancedchat.ui;

import java.util.List;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.Canvas;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** An {@link Element} with others inside. What does not fit is cut off. */
public abstract class Container extends Element {

    private static final int FOCUS = 0xFFFFFFFF;

    private Insets padding = Insets.NONE;
    private @Nullable Painter background;

    protected Container(@NotNull Length wide, @NotNull Length tall) {
        super(wide, tall);
    }

    public abstract @NotNull List<Element> children();

    protected abstract void measureChildren(int spaceWidth, int spaceHeight);

    protected abstract void placeChildren();

    @Override
    protected final void measure(int spaceWidth, int spaceHeight) {
        measureChildren(
                (wide().isContent() ? spaceWidth : width()) - padding.horizontal(),
                (tall().isContent() ? spaceHeight : height()) - padding.vertical()
        );
    }

    @Override
    protected void moveTo(int x, int y) {
        super.moveTo(x, y);
        placeChildren();
    }

    @Override
    protected void update(@NotNull Frame frame) {
        children().forEach(child -> child.update(frame));
    }

    @Override
    public void draw(@NotNull Frame frame) {
        drawBackground(frame);
        drawChildren(frame);
    }

    protected final void drawBackground(@NotNull Frame frame) {
        if (background != null) background.paint(frame.canvas(), x(), y(), width(), height());
    }

    protected final void drawChildren(@NotNull Frame frame) {
        frame.inside(
                x() + padding.left(), y() + padding.top(),
                width() - padding.horizontal(), height() - padding.vertical(),
                inner -> children().stream().filter(inner::shows).forEach(child -> drawChild(child, inner))
        );
    }

    private void drawChild(Element child, Frame frame) {
        child.draw(frame);
        if (child == root().markedFocus()) drawFocus(child, frame.canvas());
    }

    private void drawFocus(Element child, Canvas canvas) {
        canvas.fill(child.x(), child.y(), child.width(), 1, FOCUS);
        canvas.fill(child.x(), child.bottom() - 1, child.width(), 1, FOCUS);
        canvas.fill(child.x(), child.y() + 1, 1, child.height() - 2, FOCUS);
        canvas.fill(child.right() - 1, child.y() + 1, 1, child.height() - 2, FOCUS);
    }

    @Override
    protected @Nullable Element at(double x, double y) {
        if (!contains(x, y)) return null;

        for (Element child : children().reversed()) {
            Element found = child.at(x, y);
            if (found != null) return found;
        }
        return this;
    }

    @Override
    protected boolean press(@NotNull Press press) {
        return children().reversed().stream()
                .filter(child -> child.contains(press.x(), press.y()))
                .anyMatch(child -> child.press(press));
    }

    @Override
    protected boolean scroll(double x, double y, double amount) {
        return children().reversed().stream()
                .filter(child -> child.contains(x, y))
                .anyMatch(child -> child.scroll(x, y, amount));
    }

    /** Hands over everything inside, from the first to the last and from the outside to the inside. */
    public final void visit(@NotNull Consumer<Element> visitor) {
        for (Element child : children()) {
            visitor.accept(child);
            if (child instanceof Container container) container.visit(visitor);
        }
    }

    protected final void adopt(@NotNull Element child) {
        child.setParent(this);
        invalidate();
    }

    protected final void abandon(@NotNull Element child) {
        child.setParent(null);
        invalidate();
    }

    public final void setPadding(@NotNull Insets padding) {
        this.padding = padding;
        invalidate();
    }

    public final void setBackground(@NotNull Painter background) {
        this.background = background;
    }

    protected final @NotNull Insets padding() {
        return padding;
    }

}
