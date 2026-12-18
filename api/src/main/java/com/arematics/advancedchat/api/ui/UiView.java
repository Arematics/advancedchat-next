package com.arematics.advancedchat.api.ui;

import org.jetbrains.annotations.NotNull;

/** An open screen. */
public interface UiView {

    /** Shows something else in a {@link UiNode.Slot}. Everything around it keeps its state, such as focus and scrolling. */
    void replace(@NotNull String slot, @NotNull UiNode content);

    void close();

}
