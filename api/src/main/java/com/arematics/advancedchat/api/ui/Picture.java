package com.arematics.advancedchat.api.ui;

import java.nio.ByteBuffer;
import java.util.Arrays;
import org.jetbrains.annotations.NotNull;

/** A small PNG. Its size is checked before anything is unpacked, since it may come from a server. */
public final class Picture {

    public static final int MAX_BYTES = 100_000;
    public static final int MAX_SIZE = 512;

    private static final long SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int HEADER = 0x49484452;
    private static final int HEADER_LENGTH = 24;

    private final byte[] png;
    private final int width;
    private final int height;
    private final int hash;

    /** @throws IllegalArgumentException if it is not a PNG or too large */
    public Picture(byte @NotNull [] png) {
        if (png.length < HEADER_LENGTH || png.length > MAX_BYTES) throw new IllegalArgumentException("Bad picture size");

        ByteBuffer header = ByteBuffer.wrap(png);
        if (header.getLong() != SIGNATURE || header.getInt(12) != HEADER) throw new IllegalArgumentException("Not a PNG");
        this.width = header.getInt(16);
        this.height = header.getInt(20);
        if (width < 1 || height < 1 || width > MAX_SIZE || height > MAX_SIZE) {
            throw new IllegalArgumentException("Picture has more than " + MAX_SIZE + " pixels on one side");
        }
        this.png = png.clone();
        this.hash = Arrays.hashCode(png);
    }

    public byte @NotNull [] png() {
        return png.clone();
    }

    /** @return width in the proportions of the picture */
    public int widthFor(int height, int maxWidth) {
        return Math.clamp((long) height * this.width / this.height, 1, maxWidth);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Picture picture && Arrays.equals(png, picture.png);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

}
