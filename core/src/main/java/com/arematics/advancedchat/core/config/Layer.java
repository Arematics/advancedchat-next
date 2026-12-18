package com.arematics.advancedchat.core.config;

/** Where a value comes from. Later layers win, so a server can suggest something but never replace a choice of the player. */
public enum Layer {

    DEFAULT,
    SERVER_SUGGESTION,
    USER,
    SERVER_PROFILE

}
