package com.arematics.advancedchat.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Everything the player would have heard. The tests themselves are silent. */
public final class Noises {

    private static final List<String> HEARD = new CopyOnWriteArrayList<>();

    private Noises() {
    }

    public static void add(String noise) {
        HEARD.add(noise);
    }

    static boolean contains(String noise) {
        return HEARD.contains(noise);
    }

    static void forget() {
        HEARD.clear();
    }

}
