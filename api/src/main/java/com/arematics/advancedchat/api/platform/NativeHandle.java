package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.Nullable;

/**
 * Opaque value owned by the platform adapter, for example a click action or a message signature. Pure modules only
 * carry it along, so nothing is lost although they do not understand it. Implementations must define equality.
 */
public interface NativeHandle {

    /** @return name of the symbol from a resource pack this text stands for, or null if it is ordinary text */
    default @Nullable String symbol() {
        return null;
    }

}
