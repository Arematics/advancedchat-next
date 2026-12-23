package com.arematics.advancedchat.api.platform;

import org.jetbrains.annotations.NotNull;

public record ChatFrame(
        int screenWidth,
        int screenHeight,
        int pointerX,
        int pointerY,
        float scale,
        @NotNull ChatArea area
) {

}
