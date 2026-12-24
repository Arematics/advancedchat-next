package com.arematics.advancedchat.ui;

import java.util.List;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shows a part of something that is larger than itself, and glides to another part. */
public class Scroll extends Container {

    private static final int WHEEL_STEP = 15;
    private static final int KEY_STEP = 10;
    private static final double PAGE = 0.8;
    private static final double SPEED = 0.5;
    private static final double END = 0.5;

    private final Direction direction;
    private final Element content;
    private final int barSize;
    private final Painter bar;
    private double target;
    private double position;
    private double maximum;
    private boolean dragsBar;

    /** @param bar draws the scrollbar, only called if there is something to scroll */
    public Scroll(
            @NotNull Direction direction,
            @NotNull Length wide,
            @NotNull Length tall,
            @NotNull Element content,
            int barSize,
            @NotNull Painter bar
    ) {
        super(wide, tall);
        this.direction = direction;
        this.content = content;
        this.barSize = barSize;
        this.bar = bar;
        adopt(content);
    }

    @Override
    public @NotNull List<Element> children() {
        return List.of(content);
    }

    @Override
    protected void measureChildren(int spaceWidth, int spaceHeight) {
        content.resize(spaceWidth, spaceHeight);
    }

    @Override
    protected int contentWidth() {
        return content.fullWidth() + padding().horizontal();
    }

    @Override
    protected int contentHeight() {
        return content.fullHeight() + padding().vertical();
    }

    @Override
    protected void placeChildren() {
        maximum = Math.max(0, contentLength() - length());
        target = Math.clamp(target, 0, maximum + END);
        placeContent();
    }

    private void placeContent() {
        int left = x() + padding().left() + content.margins().left();
        int top = y() + padding().top() + content.margins().top();
        content.moveTo(isRow() ? left - (int) position : left, isRow() ? top : top - (int) position);
    }

    @Override
    protected void update(@NotNull Frame frame) {
        super.update(frame);
        int before = (int) position;
        position += (target - position) * Math.min(1, frame.ticks() * SPEED);
        if ((int) position != before) placeContent();
    }

    @Override
    public void draw(@NotNull Frame frame) {
        super.draw(frame);
        if (maximum > 0) drawBar(frame.canvas());
    }

    private void drawBar(Canvas canvas) {
        int barLength = barLength();
        int start = (int) (position / maximum * (length() - barLength));
        if (isRow()) {
            bar.paint(canvas, x() + padding().left() + start, barStart(), barLength, barSize);
        } else {
            bar.paint(canvas, barStart(), y() + padding().top() + start, barSize, barLength);
        }
    }

    private int barLength() {
        int whole = isRow() ? width() : height();
        return (int) Math.min(Math.floor((float) whole / contentLength() * length()), length());
    }

    private int barStart() {
        return (isRow() ? bottom() - padding().bottom() : right() - padding().right()) - barSize;
    }

    private boolean isOnBar(double x, double y) {
        return barSize > 0 && contains(x, y) && (isRow() ? y : x) >= barStart();
    }

    @Override
    protected @Nullable Element at(double x, double y) {
        return isOnBar(x, y) ? this : super.at(x, y);
    }

    @Override
    protected boolean press(@NotNull Press press) {
        dragsBar = isOnBar(press.x(), press.y());
        return dragsBar || super.press(press);
    }

    @Override
    protected void drag(@NotNull Press press, double x, double y) {
        if (!dragsBar || maximum == 0) return;

        scrollBy((isRow() ? x : y) * maximum / Math.max(1, length() - barLength()));
        position = target;
        placeContent();
    }

    @Override
    protected void release(@NotNull Press press) {
        dragsBar = false;
    }

    @Override
    protected boolean scroll(double x, double y, double amount) {
        if (!super.scroll(x, y, amount)) scrollBy(-amount * WHEEL_STEP);
        return true;
    }

    @Override
    protected boolean key(@NotNull KeyPress press) {
        int page = (int) ((isRow() ? width() : height()) * PAGE);
        switch (press.key()) {
            case LEFT -> scrollBy(isRow() ? -KEY_STEP : 0);
            case RIGHT -> scrollBy(isRow() ? KEY_STEP : 0);
            case UP -> scrollBy(isRow() ? 0 : -KEY_STEP);
            case DOWN -> scrollBy(isRow() ? 0 : KEY_STEP);
            case PAGE_UP -> scrollBy(-page);
            case PAGE_DOWN -> scrollBy(page);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean canFocus() {
        return true;
    }

    private void scrollBy(double way) {
        target = Math.clamp(target + way, 0, maximum + END);
    }

    /** @return how far the content still has to glide */
    public double remainingWay() {
        return target - position;
    }

    private int length() {
        return isRow() ? width() - padding().horizontal() : height() - padding().vertical();
    }

    private int contentLength() {
        return isRow() ? content.width() : content.height();
    }

    private boolean isRow() {
        return direction == Direction.ROW;
    }

}
