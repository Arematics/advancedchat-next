package com.arematics.advancedchat.core.layout;

/** Which messages a tab shows. */
public enum TabMatch {

    ALL(false),
    /** What the chosen filters find, also if they are only there for that. */
    FILTER(false),
    PLAYERS(false),
    SERVER(false),
    CONTAINS(true),
    REGEX(true);

    private final boolean needsText;

    TabMatch(boolean needsText) {
        this.needsText = needsText;
    }

    public boolean needsText() {
        return needsText;
    }

}
