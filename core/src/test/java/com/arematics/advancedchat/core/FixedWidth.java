package com.arematics.advancedchat.core;

import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.text.TextStyle;

/** Every character is one wide, bold ones are two. */
public class FixedWidth implements TextMeasurer {

    @Override
    public int width(String content, TextStyle style) {
        return content.codePointCount(0, content.length()) * (style.bold() ? 2 : 1);
    }

    @Override
    public int lineHeight() {
        return 9;
    }

}
