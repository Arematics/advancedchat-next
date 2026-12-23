package com.arematics.advancedchat.core.layout;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;

final class FreePlace {

    private static final int STEP = TabBar.HEIGHT + 2;

    private FreePlace() {
    }

    static @NotNull Bounds find(@NotNull List<Bounds> others, int width, int height, int screenWidth, int bottom) {
        int[] columns = others.stream()
                .flatMapToInt(other -> IntStream.of(other.right(), other.x() - width))
                .toArray();
        int[] rows = others.stream()
                .flatMapToInt(other -> IntStream.of(other.bottom() - height, other.y() - height, other.bottom()))
                .toArray();
        Stream<Bounds> candidates = IntStream.concat(IntStream.of(columns), IntStream.of(0, screenWidth - width)).boxed()
                .flatMap(x -> IntStream.concat(IntStream.of(rows), IntStream.of(bottom - height, 0))
                        .mapToObj(y -> new Bounds(x, y, width, height)));
        int step = (others.size() - 1) * STEP;
        return candidates
                .filter(place -> place.x() >= 0 && place.right() <= screenWidth)
                .filter(place -> place.y() >= 0 && place.bottom() <= bottom)
                .filter(place -> others.stream().noneMatch(place::overlaps))
                .findFirst()
                .orElseGet(() -> new Bounds(
                        Math.max(0, screenWidth - width - step), Math.clamp(step, 0, Math.max(0, bottom - height)),
                        width, height
                ));
    }

}
