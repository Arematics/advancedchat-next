package com.arematics.advancedchat.core.config;

/** Where a value comes from. Later layers win. */
public enum Layer {

    DEFAULT,
    /** From the server the profile comes from. */
    SERVER,
    /** What the player has chosen. */
    USER

}
