package com.arematics.advancedchat.gametest;

import java.util.Objects;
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

    static void passed(String name) {
        LOGGER.info("[CHECK] ok {}", name);
    }

    static void finished() {
        LOGGER.info("[CHECK] all done");
    }

}
