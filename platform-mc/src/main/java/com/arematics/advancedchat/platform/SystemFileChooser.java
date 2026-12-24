package com.arematics.advancedchat.platform;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.FileChooser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

/** The window of the operating system. It may answer on any thread, or never while it is open. */
public class SystemFileChooser implements FileChooser {

    private final Minecraft minecraft;
    private final Logger logger;
    private boolean isOpen;

    public SystemFileChooser(@NotNull Minecraft minecraft, @NotNull Logger logger) {
        this.minecraft = minecraft;
        this.logger = logger;
    }

    @Override
    public void chooseJson(int maxBytes, @NotNull Consumer<@Nullable String> onChosen) {
        if (isOpen) return;

        isOpen = true;
        open(answer -> minecraft.execute(() -> {
            isOpen = false;
            if (answer.isCancelled()) return;
            if (answer.path() == null) {
                logger.warn("Could not open the window to choose a file: {}", answer.problem());
                onChosen.accept(null);
                return;
            }
            CompletableFuture.supplyAsync(() -> read(answer.path(), maxBytes), Util.ioPool())
                    .thenAcceptAsync(onChosen, minecraft);
        }));
    }

    private void open(Consumer<Answer> onAnswer) {
        NativeFilter filter = new NativeFilter();
        SDL_DialogFileCallback[] callback = new SDL_DialogFileCallback[1];
        callback[0] = SDL_DialogFileCallback.create((userdata, files, chosenFilter) -> {
            onAnswer.accept(answer(files));
            minecraft.execute(() -> {
                filter.free();
                callback[0].free();
            });
        });
        SDLDialog.SDL_ShowOpenFileDialog(
                callback[0], 0, minecraft.getWindow().handle(), filter.buffer, (CharSequence) null, false
        );
    }

    private static Answer answer(long files) {
        if (files == 0) return new Answer(null, SDLError.SDL_GetError());

        long first = MemoryUtil.memGetAddress(files);
        return new Answer(first == 0 ? null : MemoryUtil.memUTF8(first), null);
    }

    private @Nullable String read(String path, int maxBytes) {
        try {
            Path file = Path.of(path);
            if (Files.size(file) > maxBytes) return null;
            return Files.readString(file);
        } catch (IOException | InvalidPathException exception) {
            logger.warn("Could not read the chosen file", exception);
            return null;
        }
    }

    private record Answer(@Nullable String path, @Nullable String problem) {

        private boolean isCancelled() {
            return path == null && problem == null;
        }

    }

    private static class NativeFilter {

        private final SDL_DialogFileFilter.Buffer buffer = SDL_DialogFileFilter.malloc(1);
        private final ByteBuffer name = MemoryUtil.memUTF8("JSON");
        private final ByteBuffer pattern = MemoryUtil.memUTF8("json");

        private NativeFilter() {
            buffer.get(0).set(name, pattern);
        }

        private void free() {
            buffer.free();
            MemoryUtil.memFree(name);
            MemoryUtil.memFree(pattern);
        }

    }

}
