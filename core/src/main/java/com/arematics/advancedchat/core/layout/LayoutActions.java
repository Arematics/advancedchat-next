package com.arematics.advancedchat.core.layout;

import org.jetbrains.annotations.NotNull;

/** What the windows need from the rest of the mod. */
public interface LayoutActions {

    void save(@NotNull Layout layout);

    /** Opens the editor of a tab and its window. */
    void edit(@NotNull String tab);

    @NotNull ChatTab createTab();

    /** @return the name to show, also for a tab without an own one */
    @NotNull String nameOf(@NotNull ChatTab tab);

}
