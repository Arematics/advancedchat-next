package com.arematics.advancedchat.platform.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.platform.version.GameScreen;
import com.arematics.advancedchat.ui.KeyPress;
import com.arematics.advancedchat.ui.KeyPress.Key;
import com.arematics.advancedchat.ui.Press;
import com.arematics.advancedchat.ui.Root;
import com.arematics.advancedchat.ui.screen.NodeView;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Puts a {@link NodeView} on the screen and passes on everything the player does. */
public class NodeScreen extends GameScreen {

    private final NodeView view;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private final Runnable onClosed;

    NodeScreen(
            @NotNull Component title,
            @NotNull NodeView view,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases,
            @NotNull Runnable onClosed
    ) {
        super(title);
        this.view = view;
        this.canvases = canvases;
        this.onClosed = onClosed;
    }

    public @NotNull Root root() {
        return view.root();
    }

    /** @return whether everything behind the content is blurred */
    public boolean blursBackground() {
        return view.isLarge();
    }

    @Override
    protected void init() {
        view.setScreen(width, height);
        root().setActive(true);
    }

    @Override
    public void tick() {
        view.tick();
    }

    @Override
    public void onClose() {
        view.close();
    }

    @Override
    public void removed() {
        root().setActive(false);
        onClosed.run();
    }

    @Override
    protected void drawBackground(@NotNull GuiGraphicsExtractor graphics) {
        if (!view.isLarge()) return;

        graphics.blurBeforeThisStratum();
        graphics.fill(0, 0, width, height, Palette.BACKDROP);
    }

    @Override
    protected void drawContent(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
        root().drawFrame(canvases.apply(graphics), mouseX, mouseY, ticks);
        CursorType cursor = switch (root().currentCursor()) {
            case ARROW -> CursorTypes.ARROW;
            case HAND -> CursorTypes.POINTING_HAND;
            case TEXT -> CursorTypes.IBEAM;
            case MOVE -> CursorTypes.RESIZE_ALL;
        };
        graphics.requestCursor(cursor);
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubled) {
        return root().pressed(toPress(event, doubled));
    }

    @Override
    public boolean mouseDragged(@NotNull MouseButtonEvent event, double x, double y) {
        root().dragged(toPress(event, false), x, y);
        return true;
    }

    @Override
    public boolean mouseReleased(@NotNull MouseButtonEvent event) {
        root().released(toPress(event, false));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amountX, double amountY) {
        return root().scrolled(x, y, amountY);
    }

    @Override
    public boolean keyPressed(@NotNull KeyEvent event) {
        if (root().keyPressed(toKeyPress(event))) return true;
        if (!event.isEscape()) return false;

        onClose();
        return true;
    }

    @Override
    public boolean charTyped(@NotNull CharacterEvent event) {
        return root().typed(new NativeEvent(event));
    }

    @Override
    public boolean preeditUpdated(@Nullable PreeditEvent event) {
        return root().typed(new NativeEvent(event));
    }

    @Override
    public boolean isInputCaptured() {
        return root().isTyping();
    }

    private static Press toPress(MouseButtonEvent event, boolean doubled) {
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        return new Press(event.x(), event.y(), left, doubled, new NativeEvent(event));
    }

    private static KeyPress toKeyPress(KeyEvent event) {
        Key key = switch (event.key()) {
            case InputConstants.KEY_TAB -> Key.TAB;
            case InputConstants.KEY_LEFT -> Key.LEFT;
            case InputConstants.KEY_RIGHT -> Key.RIGHT;
            case InputConstants.KEY_UP -> Key.UP;
            case InputConstants.KEY_DOWN -> Key.DOWN;
            case InputConstants.KEY_PAGEUP -> Key.PAGE_UP;
            case InputConstants.KEY_PAGEDOWN -> Key.PAGE_DOWN;
            default -> event.isSelection() ? Key.SELECT : Key.OTHER;
        };
        return new KeyPress(
                key, event.hasShiftDown(), event.hasControlDown(), event.hasAltDown(), new NativeEvent(event)
        );
    }

}
