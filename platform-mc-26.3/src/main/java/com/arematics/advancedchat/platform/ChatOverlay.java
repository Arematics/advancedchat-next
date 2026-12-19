package com.arematics.advancedchat.platform;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatDisplay;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

/** Shows a {@link ChatDisplay} in place of the vanilla chat and follows all vanilla chat options. */
public class ChatOverlay {

    private static final int LINE_HEIGHT = 9;
    private static final int BOTTOM_MARGIN = 40;
    private static final int INDENT = 4;
    private static final int WHITE = 0xFFFFFFFF;

    private final Minecraft minecraft;
    private final ChatDisplay display;
    private final TextConverter converter;
    private final PlayerHeads heads;
    private final RoundCorners corners;
    private final Logger logger;
    private boolean failed;
    private boolean vanillaShown;
    private int pointerX;
    private int pointerY;

    public ChatOverlay(
            @NotNull Minecraft minecraft,
            @NotNull ChatDisplay display,
            @NotNull TextConverter converter,
            @NotNull PlayerHeads heads,
            @NotNull RoundCorners corners,
            @NotNull Logger logger
    ) {
        this.minecraft = minecraft;
        this.display = display;
        this.converter = converter;
        this.heads = heads;
        this.corners = corners;
        this.logger = logger;
    }

    /** @return false if vanilla has to draw the chat itself */
    public boolean draw(
            @NotNull GuiGraphicsExtractor graphics,
            @NotNull Font font,
            int mouseX,
            int mouseY,
            @NotNull DisplayMode mode,
            boolean insertions
    ) {
        vanillaShown = isVanillaNeeded(mode);
        if (vanillaShown) return false;

        pointerX = mouseX;
        pointerY = mouseY;
        try {
            var pointer = new GuiCanvas.Pointer(mouseX, mouseY, mode.foreground, insertions);
            show(new GuiCanvas(graphics, font, converter, heads, corners, pointer), graphics.guiHeight(), mode);
            return true;
        } catch (RuntimeException exception) {
            // The chat must stay readable, so vanilla takes over until the next start
            failed = true;
            vanillaShown = true;
            logger.error("Chat display failed, using the vanilla chat", exception);
            return false;
        }
    }

    /** @return false if vanilla has to look for clickable text itself */
    public boolean findClickableText(@NotNull ActiveTextCollector texts, int screenHeight, @NotNull DisplayMode mode) {
        if (isVanillaNeeded(mode)) return false;

        show(new ClickCanvas(texts, converter), screenHeight, mode);
        return true;
    }

    /**
     * A click into the open chat, before vanilla looks for clickable text.
     *
     * @return whether the click is used up
     */
    public boolean press(int x, int y, int button, @NotNull EditBox input) {
        if (vanillaShown) return false;

        pointerX = x;
        pointerY = y;
        boolean primary = button == InputConstants.MOUSE_BUTTON_LEFT;
        if (!primary && button != InputConstants.MOUSE_BUTTON_RIGHT) return false;

        boolean used = display.press(x, y, primary);
        startInput(input);
        return used;
    }

    public boolean drag(int x, int y) {
        return !vanillaShown && display.drag(x, y);
    }

    public boolean release(int x, int y) {
        return !vanillaShown && display.release(x, y);
    }

    /** Puts the start text of the current tab into an input nobody has typed into. */
    public void startInput(@NotNull EditBox input) {
        if (failed) return;

        String value = input.getValue();
        String wanted = display.startInput(value);
        if (!wanted.equals(value)) input.setValue(wanted);
    }

    /** @return false if vanilla has to scroll itself */
    public boolean scroll(int lines) {
        if (vanillaShown) return false;

        display.scroll(lines);
        return true;
    }

    public void scrollToEnd() {
        display.scrollToEnd();
    }

    public void showOnly(@NotNull Predicate<GuiMessage> filter) {
        display.showOnly(Arrays.stream(GuiMessageSource.values())
                .filter(source -> filter.test(new GuiMessage(0, Component.empty(), null, source, null)))
                .map(MessageReader::toSource)
                .collect(Collectors.toUnmodifiableSet()));
    }

    /** The prompt for restricted accounts is tied closely to the vanilla chat. */
    private boolean isVanillaNeeded(DisplayMode mode) {
        return failed || mode.showRestrictedPrompt;
    }

    private void show(Canvas canvas, int screenHeight, DisplayMode mode) {
        ChatArea area = area(screenHeight, mode.foreground);
        float scale = minecraft.options.chatScale().get().floatValue();
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        display.draw(canvas, new ChatFrame(screenWidth, screenHeight, pointerX, pointerY, scale, area));

        long waiting = minecraft.gui.chatListener().queueSize();
        if (waiting == 0) return;
        canvas.layer(INDENT * scale, 0, scale, true, layer -> showWaiting(layer, area, waiting));
    }

    private ChatArea area(int screenHeight, boolean focused) {
        Options options = minecraft.options;
        double scale = options.chatScale().get();
        double spacing = options.chatLineSpacing().get();
        return new ChatArea(
                Mth.floor(ChatComponent.getWidth(options.chatWidth().get()) / scale),
                Mth.floor((screenHeight - BOTTOM_MARGIN) / scale),
                minecraft.gui.hud.getChat().getLinesPerPage(),
                (int) (LINE_HEIGHT * (spacing + 1)),
                (int) Math.round(8 * (spacing + 1) - 4 * spacing),
                options.chatOpacity().get().floatValue() * 0.9f + 0.1f,
                options.textBackgroundOpacity().get().floatValue(),
                focused
        );
    }

    /** Messages held back by the chat delay option. A click on the line shows the next one. */
    private void showWaiting(Canvas canvas, ChatArea area, long waiting) {
        Component text = Component.translatable("chat.queue", waiting).withStyle(style -> style
                .withClickEvent(new ClickEvent.Custom(ChatComponent.QUEUE_EXPAND_ID, Optional.empty()))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.queue.tooltip"))));
        canvas.text(converter.toChatText(text), 0, area.bottom() + 1, WHITE);
    }

}
