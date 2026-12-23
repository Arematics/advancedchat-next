package com.arematics.advancedchat.core.filter;

public enum FilterMatch {

    CONTAINS(true),
    REGEX(true),
    ANY(false);

    private final boolean needsText;

    FilterMatch(boolean needsText) {
        this.needsText = needsText;
    }

    public boolean needsText() {
        return needsText;
    }

}
