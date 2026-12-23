package com.arematics.advancedchat.core.layout;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatDisplay;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.ui.PanelPlace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The chat of the player. For a while it can show an example in its place, which looks open but does not react. */
public class FreezableChat implements ChatDisplay, PanelPlace {

    private static final int MARGIN = 4;
    private static final int NOWHERE = -1;

    private final ChatLayout chat;
    private @Nullable ChatLayout example;
    private @Nullable ChatFrame frame;

    public FreezableChat(@NotNull ChatLayout chat) {
        this.chat = chat;
    }

    /** Messages still arrive, the player sees them after {@link #thaw()}. */
    public void freeze(@NotNull ChatLayout example) {
        this.example = example;
    }

    public void thaw() {
        example = null;
    }

    @Override
    public void draw(@NotNull Canvas canvas, @NotNull ChatFrame frame) {
        this.frame = frame;
        if (example == null) {
            chat.draw(canvas, frame);
        } else {
            example.draw(canvas, opened(frame));
        }
    }

    /** @return where the panel covers as little of the example as possible, preferably at the top */
    @Override
    public @NotNull Position find(int screenWidth, int screenHeight, int width, int height) {
        int center = (screenWidth - width) / 2;
        int right = screenWidth - width - MARGIN;
        List<Bounds> windows = example == null || frame == null ? List.of() : example.windowsIn(opened(frame));
        return IntStream.of(MARGIN, (screenHeight - height) / 2).boxed()
                .flatMap(y -> IntStream.of(center, right, MARGIN).mapToObj(x -> new Bounds(x, y, width, height)))
                .min(Comparator.comparingInt(place -> windows.stream().mapToInt(place::covered).sum()))
                .map(place -> new Position(Math.max(0, place.x()), Math.max(0, place.y())))
                .orElseThrow();
    }

    private static ChatFrame opened(ChatFrame frame) {
        ChatArea area = frame.area();
        return new ChatFrame(
                frame.screenWidth(), frame.screenHeight(), NOWHERE, NOWHERE, frame.scale(),
                new ChatArea(
                        area.width(), area.bottom(), area.lines(), area.lineHeight(), area.textOffset(),
                        area.textOpacity(), area.backgroundOpacity(), true
                )
        );
    }

    @Override
    public void scroll(int lines) {
        chat.scroll(lines);
    }

    @Override
    public void scrollToEnd() {
        chat.scrollToEnd();
    }

    @Override
    public void showOnly(@NotNull Set<MessageSource> sources) {
        chat.showOnly(sources);
    }

    @Override
    public boolean press(int x, int y, boolean primary) {
        return chat.press(x, y, primary);
    }

    @Override
    public boolean drag(int x, int y) {
        return chat.drag(x, y);
    }

    @Override
    public boolean release(int x, int y) {
        return chat.release(x, y);
    }

    @Override
    public @NotNull String startInput(@NotNull String input) {
        return chat.startInput(input);
    }

}
