package com.arematics.advancedchat.api.platform;

/**
 * Opaque value owned by the platform adapter, for example a click action or a message signature. Pure modules only
 * carry it along, so nothing is lost although they do not understand it. Implementations must define equality.
 */
public interface NativeHandle {

}
