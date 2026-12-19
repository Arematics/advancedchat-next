package com.arematics.advancedchat.core.config;

/** Where a value comes from. Later layers win. */
public enum Layer {

    DEFAULT,
    USER,
    /** From the configuration of the current server, if the player has accepted it. Gone after leaving. */
    SERVER,
    /** What the player has changed about the configuration of the server. Other servers do not notice it. */
    USER_ON_SERVER

}
