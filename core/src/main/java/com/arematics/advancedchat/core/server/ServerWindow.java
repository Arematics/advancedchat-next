package com.arematics.advancedchat.core.server;

import java.util.List;
import com.arematics.advancedchat.core.layout.Placement;
import org.jetbrains.annotations.NotNull;

public record ServerWindow(@NotNull List<String> tabs, @NotNull Placement placement) {

    public ServerWindow {
        tabs = List.copyOf(tabs);
    }

    public boolean isMain() {
        return tabs.isEmpty();
    }

}
