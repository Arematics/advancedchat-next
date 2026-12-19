package com.arematics.advancedchat.core.filter;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Tabs that show what a filter finds. */
public interface FilterTabs {

    /** For filters of a server the player is not on, its tabs are not there. */
    FilterTabs NONE = new FilterTabs() {

        @Override
        public @Nullable String tabOf(@NotNull ChatFilter filter) {
            return null;
        }

        @Override
        public void create(@NotNull ChatFilter filter, @NotNull String name) {
        }

    };

    /** @return name of the first tab that shows its messages, or null */
    @Nullable String tabOf(@NotNull ChatFilter filter);

    /** Creates a tab only for the messages of this filter. */
    void create(@NotNull ChatFilter filter, @NotNull String name);

}
