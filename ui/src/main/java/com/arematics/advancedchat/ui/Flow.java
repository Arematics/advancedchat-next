package com.arematics.advancedchat.ui;

import java.util.ArrayList;
import java.util.List;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import org.jetbrains.annotations.NotNull;

/** Elements next to or below each other. Those in a row are centered. */
public class Flow extends Container {

    private final Direction direction;
    private final int gap;
    private final List<Element> children = new ArrayList<>();

    public Flow(@NotNull Direction direction, @NotNull Length wide, @NotNull Length tall, int gap) {
        super(wide, tall);
        this.direction = direction;
        this.gap = gap;
    }

    public final @NotNull Flow add(@NotNull Element child) {
        return add(children.size(), child);
    }

    public final @NotNull Flow add(int index, @NotNull Element child) {
        children.add(index, child);
        adopt(child);
        return this;
    }

    public final void remove(@NotNull Element child) {
        if (children.remove(child)) abandon(child);
    }

    public final void clear() {
        List.copyOf(children).forEach(this::remove);
    }

    @Override
    public final @NotNull List<Element> children() {
        return children;
    }

    @Override
    protected void measureChildren(int spaceWidth, int spaceHeight) {
        children.stream().filter(child -> !isExpanding(child)).forEach(child -> child.resize(spaceWidth, spaceHeight));

        int used = shown().stream().filter(child -> !isExpanding(child)).mapToInt(this::length).sum() + gaps();
        int freeWidth = isRow() ? Math.max(0, spaceWidth - used) : spaceWidth;
        int freeHeight = isRow() ? spaceHeight : Math.max(0, spaceHeight - used);
        children.stream().filter(this::isExpanding).forEach(child -> child.resize(freeWidth, freeHeight));
    }

    @Override
    protected void placeChildren() {
        int room = height() - padding().vertical();
        int position = 0;
        for (Element child : shown()) {
            int left = x() + padding().left() + child.margins().left();
            int top = y() + padding().top() + child.margins().top();
            if (isRow()) {
                child.moveTo(left + position, top + room / 2 - child.fullHeight() / 2);
            } else {
                child.moveTo(left, top + position);
            }
            position += length(child) + gap;
        }
    }

    @Override
    protected int contentWidth() {
        int content = isRow() ? totalLength() : shown().stream().mapToInt(Element::fullWidth).max().orElse(0);
        return content + padding().horizontal();
    }

    @Override
    protected int contentHeight() {
        int content = isRow() ? shown().stream().mapToInt(Element::fullHeight).max().orElse(0) : totalLength();
        return content + padding().vertical();
    }

    private int totalLength() {
        return shown().stream().mapToInt(this::length).sum() + gaps();
    }

    private int gaps() {
        return gap * Math.max(0, shown().size() - 1);
    }

    /** An empty child takes no room, not even the gap around it. */
    private List<Element> shown() {
        return children.stream().filter(child -> !(child instanceof Flow flow && flow.isEmpty())).toList();
    }

    private boolean isEmpty() {
        return tall().isContent() && shown().isEmpty();
    }

    private int length(Element child) {
        return isRow() ? child.fullWidth() : child.fullHeight();
    }

    private boolean isExpanding(Element child) {
        return child.wide().isExpanding() || child.tall().isExpanding();
    }

    private boolean isRow() {
        return direction == Direction.ROW;
    }

}
