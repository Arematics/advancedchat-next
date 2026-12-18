package com.arematics.advancedchat.api.platform;

import com.arematics.advancedchat.api.text.TextStyle;
import org.jetbrains.annotations.NotNull;

public interface TextMeasurer {

    int width(@NotNull String content, @NotNull TextStyle style);

    int lineHeight();

}
