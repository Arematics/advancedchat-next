package com.arematics.advancedchat.server;

import java.util.Objects;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

class Connection {

    private volatile @Nullable JsonObject config;
    private boolean informed;
    private boolean paused;

    boolean setConfig(@Nullable JsonObject config) {
        boolean changed = !informed || !Objects.equals(config, this.config);
        this.informed = true;
        this.config = config;
        return changed;
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }

    boolean isPaused() {
        return paused;
    }

    @Nullable JsonObject config() {
        return config;
    }

}
