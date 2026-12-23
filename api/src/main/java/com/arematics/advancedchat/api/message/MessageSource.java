package com.arematics.advancedchat.api.message;

/** How a message has reached the game. {@link ChatMessage#isFromPlayer} tells whether a player wrote it. */
public enum MessageSource {

    /** Sent as a chat message of a player. */
    PLAYER,
    /** Sent by the server, which can also be a message of a player in its own format. */
    SERVER,
    /** Made by the game or a mod on this computer. */
    CLIENT

}
