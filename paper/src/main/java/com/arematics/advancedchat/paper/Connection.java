package com.arematics.advancedchat.paper;

import java.util.Objects;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/** What a player with the mod was told. */
class Connection {

    private @Nullable JsonObject config;
    private boolean informed;

    /** @return false if the player knows this already */
    boolean setConfig(@Nullable JsonObject config) {
        boolean changed = !informed || !Objects.equals(config, this.config);
        this.informed = true;
        this.config = config;
        return changed;
    }

    @Nullable JsonObject config() {
        return config;
    }

}
