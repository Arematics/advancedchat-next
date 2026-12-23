package com.arematics.advancedchat.core.layout;

public enum TabMatch {

    ALL(false),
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
