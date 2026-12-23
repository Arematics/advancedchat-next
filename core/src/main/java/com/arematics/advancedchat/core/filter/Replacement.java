package com.arematics.advancedchat.core.filter;

public enum Replacement {

    KEEP(false),
    HIDE(false),
    FOUND_TEXT(true),
    WHOLE_MESSAGE(true),
    RAINBOW(false),
    BACKWARDS(false),
    ROMAN(false),
    OWO(false);

    private final boolean needsText;

    Replacement(boolean needsText) {
        this.needsText = needsText;
    }

    public boolean needsText() {
        return needsText;
    }

}
