package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiView;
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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

class UiNodeScreen extends BaseOwoScreen<FlowLayout> implements UiView {

    private static final int PANEL_PERCENT = 90;

    private final @Nullable Screen parent;
    private final UiNode node;
    private final UiHandler handler;
    private final Function<ChatText, Component> textConverter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private @Nullable UiNodeComponents components;

    /** @param parent shown again after closing */
    UiNodeScreen(
            @NotNull Component title,
            @Nullable Screen parent,
            @NotNull UiNode node,
            @NotNull UiHandler handler,
            @NotNull Function<ChatText, Component> textConverter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases
    ) {
        super(title);
        this.parent = parent;
        this.canvases = canvases;
        this.node = node;
        this.handler = handler;
        this.textConverter = textConverter;
    }

    @Override
    public void replace(@NotNull String slot, @NotNull UiNode content) {
        if (components != null) components.replace(slot, content);
    }

    @Override
    public void close() {
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        super.removed();
        handler.onClose();
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, UIContainers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout root) {
        components = new UiNodeComponents(this, root, handler, textConverter, canvases);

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
