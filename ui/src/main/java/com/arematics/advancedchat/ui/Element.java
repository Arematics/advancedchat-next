package com.arematics.advancedchat.ui;

import java.util.Objects;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.text.ChatText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A part of the user interface. All coordinates are GUI pixels of the whole screen.
 * <p>
 * The {@link Root} finds sizes from the outside to the inside and places everything after that. Whoever changes
 * something that needs another size has to call {@link #invalidate()}.
 */
public abstract class Element {

    private Length wide;
    private Length tall;
    private Insets margins = Insets.NONE;
    private int x;
    private int y;
    private int width;
    private int height;
    private @Nullable Container parent;
    private @Nullable String id;
    private @Nullable ChatText tooltip;

    protected Element(@NotNull Length wide, @NotNull Length tall) {
        this.wide = wide;
        this.tall = tall;
    }

    public abstract void draw(@NotNull Frame frame);

    /** Called once before each frame. */
    protected void update(@NotNull Frame frame) {
    }

    /** Prepares {@link #contentWidth()} and {@link #contentHeight()}. All sizes that do not depend on them are set. */
    protected void measure(int spaceWidth, int spaceHeight) {
    }

    protected int contentWidth() {
        throw new IllegalStateException(getClass().getSimpleName() + " has no width of its own");
    }

    protected int contentHeight() {
        throw new IllegalStateException(getClass().getSimpleName() + " has no height of its own");
    }

    void resize(int spaceWidth, int spaceHeight) {
        if (!wide.isContent()) width = wide.of(spaceWidth - margins.horizontal());
        if (!tall.isContent()) height = tall.of(spaceHeight - margins.vertical());
        measure(spaceWidth, spaceHeight);
        if (wide.isContent()) width = contentWidth();
        if (tall.isContent()) height = contentHeight();
    }

    protected void moveTo(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /** @return the innermost element at this point, or null */
    protected @Nullable Element at(double x, double y) {
        return contains(x, y) ? this : null;
    }

    public final boolean contains(double x, double y) {
        return x >= this.x && x < right() && y >= this.y && y < bottom();
    }

    /** @return whether nothing else gets this press */
    protected boolean press(@NotNull Press press) {
        return false;
    }

    /** The mouse moves with a pressed button. Only the focused element gets this. */
    protected void drag(@NotNull Press press, double x, double y) {
    }

    /** The mouse button goes up. Only the focused element gets this. */
    protected void release(@NotNull Press press) {
    }

    protected boolean scroll(double x, double y, double amount) {
        return false;
    }

    protected boolean key(@NotNull KeyPress press) {
        return false;
    }

    protected boolean type(@NotNull NativeHandle character) {
        return false;
    }

    protected boolean canFocus() {
        return false;
    }

    /** @return whether keys belong to it even if they usually have another meaning */
    protected boolean takesKeysFirst() {
        return false;
    }

    protected void focusChanged(boolean focused) {
    }

    protected @NotNull Cursor cursor() {
        return Cursor.ARROW;
    }

    /** Explains the element to a player who points at it. */
    protected boolean showHint(@NotNull Frame frame) {
        if (tooltip == null) return false;

        root().platform().showTooltip(frame.canvas(), tooltip, frame.mouseX(), frame.mouseY());
        return true;
    }

    public final void invalidate() {
        Root root = findRoot();
        if (root != null) root.needsLayout();
    }

    /** @return whether the mouse is above it and nothing covers it */
    protected final boolean isPointed() {
        return root().pointed() == this;
    }

    protected final boolean isFocused() {
        return root().focused() == this;
    }

    public final @NotNull Root root() {
        return Objects.requireNonNull(findRoot(), "Not part of a screen");
    }

    @Nullable Root findRoot() {
        return parent == null ? null : parent.findRoot();
    }

    public final @Nullable Container parent() {
        return parent;
    }

    final void setParent(@Nullable Container parent) {
        this.parent = parent;
    }

    public final void setSize(@NotNull Length wide, @NotNull Length tall) {
        this.wide = wide;
        this.tall = tall;
        invalidate();
    }

    public final void setMargins(@NotNull Insets margins) {
        this.margins = margins;
        invalidate();
    }

    public final void setTooltip(@NotNull ChatText tooltip) {
        this.tooltip = tooltip;
    }

    public final void setId(@NotNull String id) {
        this.id = id;
    }

    public final @Nullable String id() {
        return id;
    }

    public final @NotNull Length wide() {
        return wide;
    }

    public final @NotNull Length tall() {
        return tall;
    }

    public final @NotNull Insets margins() {
        return margins;
    }

    public final int x() {
        return x;
    }

    public final int y() {
        return y;
    }

    public final int width() {
        return width;
    }

    public final int height() {
        return height;
    }

    public final int right() {
        return x + width;
    }

    public final int bottom() {
        return y + height;
    }

    final int fullWidth() {
        return width + margins.horizontal();
    }

    final int fullHeight() {
        return height + margins.vertical();
    }

}
