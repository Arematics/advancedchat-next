package com.arematics.advancedchat.ui;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

class UiNodeScreen extends BaseOwoScreen<FlowLayout> implements UiView {

    private static final int MAX_WIDTH = 480;
    private static final int MAX_HEIGHT = 320;
    private static final int SMALL_WIDTH = 212;
    private static final int MARGIN = 10;
    private static final int LOGO_HEIGHT = 22;
    private static final int MAX_LOGO_WIDTH = 90;

    private final @Nullable Screen parent;
    private final UiNode node;
    private final UiHandler handler;
    private final Theme theme;
    private final Function<ChatText, Component> textConverter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private final Symbols symbols;
    private final @Nullable PanelPlace place;
    private @Nullable UiNodeComponents components;
    private @Nullable FlowLayout panel;
    private @Nullable FlowLayout header;
    private @Nullable Picture shownLogo;

    /**
     * @param parent shown again after closing
     * @param place  for a small panel in front of the game, or null for a screen of its own
     */
    UiNodeScreen(
            @NotNull Component title,
            @Nullable Screen parent,
            @NotNull UiNode node,
            @NotNull UiHandler handler,
            @NotNull Supplier<UiTheme> colors,
            @NotNull Function<ChatText, Component> textConverter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases,
            @NotNull Symbols symbols,
            @Nullable PanelPlace place
    ) {
        super(title);
        this.place = place;
        this.parent = parent;
        this.canvases = canvases;
        this.symbols = symbols;
        this.node = node;
        this.handler = handler;
        this.theme = new Theme(canvases, colors);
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

    /** Also runs when the size of the game window changes and when the player comes back from another screen. */
    @Override
    protected void init() {
        super.init();
        if (panel == null) return;

        panel.sizing(panelWidth(), panelHeight());
        replaceHeader();
        move();
    }

    /** Colors are asked for every frame, but another logo also needs another place. */
    @Override
    public void tick() {
        super.tick();
        if (panel != null && !Objects.equals(shownLogo, theme.look().logo())) replaceHeader();
        move();
    }

    private void move() {
        if (panel == null || place == null) return;

        PanelPlace.Position found = place.find(width, height, panel.width(), panel.height());
        if (found.x() != panel.x() || found.y() != panel.y()) {
            panel.positioning(Positioning.absolute(found.x(), found.y()));
        }
    }

    private void replaceHeader() {
        FlowLayout replacement = header();
        // In one step, otherwise the lists below are shorter for a moment and lose their position
        panel.<FlowLayout>configure(content -> content.removeChild(header).child(0, replacement));
        header = replacement;
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, UIContainers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout root) {
        components = new UiNodeComponents(this, root, handler, textConverter, canvases, symbols, theme);

        panel = UIContainers.verticalFlow(panelWidth(), panelHeight());
        header = header();
        panel.child(header)
                .child(components.createRoot(node))
                .gap(UiNodeComponents.GAP)
                .padding(Insets.of(8))
                .surface(theme.panel());

        if (place != null) {
            root.child(panel);
            return;
        }
        root.child(panel)
                .horizontalAlignment(HorizontalAlignment.CENTER)
                .verticalAlignment(VerticalAlignment.CENTER)
                .surface(Surface.blur(4, 8).and(Surface.flat(Palette.BACKDROP)));
    }

    private FlowLayout header() {
        Component name = title.copy().withStyle(ChatFormatting.BOLD);
        FlowLayout header = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        Picture logo = theme.look().logo();
        shownLogo = logo;
        if (logo != null) {
            int width = logo.widthFor(LOGO_HEIGHT, MAX_LOGO_WIDTH);
            header.child(new PictureComponent(theme, logo, width, LOGO_HEIGHT).id("title:logo"));
        }
        header.child(UIComponents.label(name).color(Color.ofArgb(Palette.TEXT)).horizontalSizing(Sizing.expand()));
        header.child(new FlatButton(theme, Look.QUIET, Component.literal("×"), ignored -> onClose()))
                .verticalAlignment(VerticalAlignment.CENTER)
                .padding(Insets.left(2));
        header.gap(UiNodeComponents.GAP);
        return header;
    }

    private Sizing panelWidth() {
        return Sizing.fixed(Math.min(place == null ? MAX_WIDTH : SMALL_WIDTH, width - 2 * MARGIN));
    }

    private Sizing panelHeight() {
        return place != null ? Sizing.content() : Sizing.fixed(Math.min(MAX_HEIGHT, height - 2 * MARGIN));
    }

}
