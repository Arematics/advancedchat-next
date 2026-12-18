package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

class UiNodeScreen extends BaseOwoScreen<FlowLayout> {

    private static final int PANEL_PERCENT = 80;

    private final UiNode node;
    private final UiHandler handler;
    private final Function<ChatText, Component> textConverter;

    UiNodeScreen(
            @NotNull Component title,
            @NotNull UiNode node,
            @NotNull UiHandler handler,
            @NotNull Function<ChatText, Component> textConverter
    ) {
        super(title);
        this.node = node;
        this.handler = handler;
        this.textConverter = textConverter;
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, UIContainers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout root) {
        UiNodeComponents components = new UiNodeComponents(this, root, handler, textConverter);

        FlowLayout panel = UIContainers.verticalFlow(Sizing.fill(PANEL_PERCENT), Sizing.fill(PANEL_PERCENT));
        panel.child(UIComponents.label(title).shadow(true))
                .child(components.createRoot(node))
                .gap(UiNodeComponents.GAP)
                .padding(Insets.of(8))
                .surface(Surface.DARK_PANEL);

        root.child(panel)
                .horizontalAlignment(HorizontalAlignment.CENTER)
                .verticalAlignment(VerticalAlignment.CENTER)
                .surface(Surface.blur(4, 8));
    }

}
