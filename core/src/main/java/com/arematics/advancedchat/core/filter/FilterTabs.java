package com.arematics.advancedchat.core.filter;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Tabs that show what a filter finds. */
public interface FilterTabs {

    /** @return name of the first tab that shows its messages, or null */
    @Nullable String tabOf(@NotNull ChatFilter filter);

    /** Creates a tab only for the messages of this filter. */
    void create(@NotNull ChatFilter filter, @NotNull String name);

}
