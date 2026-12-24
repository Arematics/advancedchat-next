package com.arematics.advancedchat.gametest;

import java.nio.file.Path;
import java.util.Objects;
import org.jetbrains.annotations.Nullable;

/** What the window of the operating system answers in a test, as it would come to the front. */
public class ChosenFile {

    private static @Nullable Path next;

    private ChosenFile() {
    }

    static void set(Path file) {
        next = file;
    }

    static boolean isWaiting() {
        return next != null;
    }

    public static Path take() {
        Path file = Objects.requireNonNull(next);
        next = null;
        return file;
    }

}
