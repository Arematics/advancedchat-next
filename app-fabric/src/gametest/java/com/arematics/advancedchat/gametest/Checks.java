package com.arematics.advancedchat.gametest;

import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class Checks {

    private static final Logger LOGGER = LoggerFactory.getLogger("advancedchat-gametest");

    private Checks() {
    }

    static void check(String name, boolean passed) {
        if (!passed) throw new AssertionError(name);
        passed(name);
    }

    static void equal(String name, Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(name + ": expected " + expected + " but was " + actual);
        }
        passed(name);
    }

    static void contains(String name, Set<String> expected, Set<String> actual) {
        Set<String> missing = new TreeSet<>(expected);
        missing.removeAll(actual);
        equal("missing " + name, Set.of(), missing);
    }

    static void passed(String name) {
        LOGGER.info("[CHECK] ok {}", name);
    }

    static void finished() {
        LOGGER.info("[CHECK] all done");
    }

}
