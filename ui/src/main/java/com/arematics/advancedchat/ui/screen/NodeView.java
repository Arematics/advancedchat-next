package com.arematics.advancedchat.ui.screen;

import java.util.Objects;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Flow;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Root;
import com.arematics.advancedchat.ui.UiPlatform;
import com.arematics.advancedchat.ui.control.FlatButton;
import com.arematics.advancedchat.ui.control.Label;
import com.arematics.advancedchat.ui.control.PictureElement;
import com.arematics.advancedchat.ui.control.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A panel with a title, a button to close it and what a {@link UiNode} describes. The adapter of a Minecraft version
 * only has to put it on a screen: it passes on size, frames and input through {@link #root()}.
 */
public class NodeView implements UiView {

    private static final int MAX_WIDTH = 480;
    private static final int MAX_HEIGHT = 320;
    private static final int SMALL_WIDTH = 212;
    private static final int MARGIN = 10;
    private static final int PADDING = 8;
    private static final int LOGO_HEIGHT = 22;
    private static final int MAX_LOGO_WIDTH = 90;
    private static final PanelPlace CENTER = (screenWidth, screenHeight, width, height) ->
            new PanelPlace.Position(screenWidth / 2 - width / 2, (screenHeight - height) / 2);

    private final Root root;
    private final Theme theme;
    private final ChatText title;
    private final NodeBuilder builder;
    private final Flow panel;
    private final @Nullable PanelPlace place;
    private final Runnable onClose;
    private Element header;
    private @Nullable Picture shownLogo;

    /** @param place where to put a small panel, or null for a large one in the middle */
    public NodeView(
            @NotNull UiPlatform platform,
            @NotNull Symbols symbols,
            @NotNull ChatText title,
            @NotNull UiNode content,
            @NotNull UiHandler handler,
            @NotNull Supplier<UiTheme> colors,
            @Nullable PanelPlace place,
            @NotNull Runnable onClose
    ) {
        this.title = title;
        this.place = place;
        this.onClose = onClose;
        this.theme = new Theme(platform, colors);
        this.root = new Root(platform, place == null ? CENTER : place);
        this.builder = new NodeBuilder(root, handler, symbols, theme);
        this.header = createHeader();
        this.panel = new Flow(Direction.COLUMN, Length.content(), Length.content(), NodeBuilder.SECTION_GAP);
        panel.setPadding(Insets.all(PADDING));
        panel.setBackground(theme.panel());
        panel.add(header).add(builder.createRoot(content));
        root.setContent(panel);
    }

    public @NotNull Root root() {
        return root;
    }

    /** @return whether it wants the attention of the player, so the game behind it should step back */
    public boolean isLarge() {
        return place == null;
    }

    public void setScreen(int width, int height) {
        panel.setSize(
                Length.fixed(Math.min(isLarge() ? MAX_WIDTH : SMALL_WIDTH, width - 2 * MARGIN)),
                isLarge() ? Length.fixed(Math.min(MAX_HEIGHT, height - 2 * MARGIN)) : Length.content()
        );
        root.setScreen(width, height);
        root.settle();
    }

    /** Called in every tick of the game, to follow changes from the outside. */
    public void tick() {
        if (!Objects.equals(shownLogo, theme.look().logo())) replaceHeader();
        if (place == null) return;

        PanelPlace.Position found = place.find(root.width(), root.height(), panel.width(), panel.height());
        if (found.x() != panel.x() || found.y() != panel.y()) panel.invalidate();
    }

    @Override
    public void replace(@NotNull String slot, @NotNull UiNode content) {
        root.queue(() -> builder.replace(slot, content));
    }

    @Override
    public void close() {
        onClose.run();
    }

    private void replaceHeader() {
        panel.remove(header);
        header = createHeader();
        panel.add(0, header);
    }

    private Element createHeader() {
        Flow created = new Flow(Direction.ROW, Length.fill(100), Length.content(), NodeBuilder.GAP);
        created.setPadding(Insets.left(2));
        shownLogo = theme.look().logo();
        if (shownLogo != null) {
            Element logo = new PictureElement(shownLogo, shownLogo.widthFor(LOGO_HEIGHT, MAX_LOGO_WIDTH), LOGO_HEIGHT);
            logo.setId("title:logo");
            created.add(logo);
        }
        ChatText name = new ChatText(title.spans().stream().map(this::bold).toList());
        return created
                .add(new Label(theme.platform(), name, Length.expand(100)))
                .add(new FlatButton(theme, Look.QUIET, ChatText.of("×"), this::close));
    }

    private TextSpan bold(TextSpan span) {
        TextStyle style = span.style();
        return new TextSpan(span.content(), new TextStyle(
                style.color(), true, style.italic(), style.underlined(), style.strikethrough(), style.obfuscated(),
                style.handle()
        ));
    }

}
