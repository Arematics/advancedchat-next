package com.arematics.advancedchat.ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.CheckboxComponent;
import io.wispforest.owo.ui.component.DropdownComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import io.wispforest.owo.ui.util.FocusHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Turns a tree of {@link UiNode}s into owo-ui components. Component ids equal the node ids. */
class UiNodeComponents {

    static final int GAP = 4;

    private static final int ROW_GAP = 6;

    /** Size of elements that would fill their parent, but sit in a scrolling one without a limit. */
    private static final int UNBOUNDED_SIZE = 150;

    private static final int SLIDER_WIDTH = 80;

    private static final int VISIBLE_OPTIONS = 5;
    private static final int PAGE_GAP = 2;
    private static final int SCROLLBAR_GAP = 3;
    private static final Insets CARD_PADDING = Insets.of(5, 5, 8, 8);
    private static final Insets OPTION_MARGINS = Insets.of(4, 4, 7, 7);

    private final Map<String, Slot> slots = new HashMap<>();
    private final Screen screen;
    private final FlowLayout root;
    private final UiHandler handler;
    private final Function<ChatText, Component> textConverter;
    private final Function<GuiGraphicsExtractor, Canvas> canvases;
    private final Symbols symbols;
    private final Theme theme;

    UiNodeComponents(
            @NotNull Screen screen,
            @NotNull FlowLayout root,
            @NotNull UiHandler handler,
            @NotNull Function<ChatText, Component> textConverter,
            @NotNull Function<GuiGraphicsExtractor, Canvas> canvases,
            @NotNull Symbols symbols,
            @NotNull Theme theme
    ) {
        this.canvases = canvases;
        this.symbols = symbols;
        this.theme = theme;
        this.screen = screen;
        this.root = root;
        this.handler = handler;
        this.textConverter = textConverter;
    }

    @NotNull UIComponent createRoot(@NotNull UiNode node) {
        return create(node, new Space(Sizing.fill(100), Sizing.expand()));
    }

    void replace(@NotNull String id, @NotNull UiNode content) {
        // Usually called by an element that is still handling a click and may be replaced itself
        root.queue(() -> {
            Slot slot = slots.get(id);
            if (slot == null) return;

            UIComponent replacement = create(content, slot.space);
            // In one step, otherwise a list around it is shorter for a moment and loses its position
            slot.container.<FlowLayout>configure(container -> container.clearChildren().child(replacement));
            releaseLostFocus();
        });
    }

    private void releaseLostFocus() {
        FocusHandler focus = root.focusHandler();
        if (focus == null || focus.focused() == null) return;

        UIComponent ancestor = focus.focused();
        while (ancestor != null && ancestor != root) ancestor = ancestor.parent();
        if (ancestor == null) focus.focus(null, UIComponent.FocusSource.MOUSE_CLICK);
    }

    private UIComponent create(UiNode node, Space space) {
        return switch (node) {
            case UiNode.Label label -> UIComponents.label(textConverter.apply(withSymbols(label.text())))
                    .color(Color.ofArgb(Palette.TEXT))
                    .horizontalSizing(space.wide);
            case UiNode.Button button -> new FlatButton(
                    theme, button.look(), textConverter.apply(button.text()),
                    ignored -> handler.onClick(button.id())
            ).id(button.id());
            case UiNode.TextInput input -> createInput(input, space);
            case UiNode.Toggle toggle -> createToggle(toggle);
            case UiNode.Choice choice -> createChoice(choice);
            case UiNode.Picker picker -> createPicker(picker);
            case UiNode.Slider slider -> createSlider(slider);
            case UiNode.ColorPicker picker -> new ColorInput(theme, picker.rgb(), rgb ->
                    handler.onChange(picker.id(), String.format("#%06X", rgb))).id(picker.id());
            case UiNode.Drawing drawing -> new DrawingComponent(drawing.painter(), canvases)
                    .sizing(space.wide, Sizing.fixed(drawing.height()));
            case UiNode.Entry entry -> createEntry(entry, space);
            case UiNode.Card card -> UIContainers.verticalFlow(space.wide, Sizing.content())
                    .child(create(card.content(), Space.COLUMN))
                    .padding(CARD_PADDING)
                    .surface(theme.card());
            case UiNode.Sized sized -> createSized(sized, space);
            case UiNode.Slot slot -> createSlot(slot, space);
            case UiNode.Group group -> createGroup(group, space);
        };
    }

    /** Labels quote what filters search for. */
    private ChatText withSymbols(ChatText text) {
        return new ChatText(text.spans().stream()
                .flatMap(span -> symbols.show(span.content(), span.style()).spans().stream())
                .toList());
    }

    private UIComponent createInput(UiNode.TextInput input, Space space) {
        TextField box = input.symbols()
                ? new SymbolField(theme, Sizing.fill(100), symbols, textConverter, input.maxLength())
                : new TextField(theme, Sizing.fill(100));
        // The limit has to be known first, otherwise a longer value is cut to the default length
        box.setMaxLength(input.maxLength());
        box.text(input.value());
        box.setHint(Component.literal(input.hint()).withStyle(ChatFormatting.DARK_GRAY));
        box.onChanged().subscribe(value -> handler.onChange(input.id(), box.written(value)));
        box.id(input.id());

        // A text box has margins, with them it would stick out of a row it shares with others
        return UIContainers.verticalFlow(space.wide, Sizing.content()).child(box).padding(Insets.right(1));
    }

    private UIComponent createToggle(UiNode.Toggle toggle) {
        CheckboxComponent checkbox = new Switch(theme, textConverter.apply(toggle.text()), toggle.value());
        checkbox.onChanged(value -> handler.onChange(toggle.id(), value.toString()));
        return checkbox.id(toggle.id());
    }

    private UIComponent createSlider(UiNode.Slider slider) {
        StepSlider component = new StepSlider(
                theme, SLIDER_WIDTH, slider.min(), slider.max(), slider.step(), slider.value()
        );
        component.onChanged().subscribe(ignored ->
                handler.onChange(slider.id(), Integer.toString(component.steppedValue())));
        component.id(slider.id());
        // The value is drawn in front of it
        int valueWidth = Minecraft.getInstance().font.width(Integer.toString(slider.max())) + StepSlider.VALUE_GAP;
        return UIContainers.horizontalFlow(Sizing.content(), Sizing.content())
                .child(UIContainers.verticalFlow(Sizing.fixed(valueWidth), Sizing.fixed(0)))
                .child(component);
    }

    private UIComponent createEntry(UiNode.Entry entry, Space space) {
        // Everything in it is in one row, even if it is alone
        UiNode.Group row = new UiNode.Group(Direction.ROW, false, entry.content());
        FlowLayout content = createFlow(row, Space.ENTRY.wide, Space.ENTRY.tall, rowSpace(row));
        return new EntryRow(theme, space.wide, content, textConverter.apply(withSymbols(entry.hint())));
    }

    private UIComponent createSized(UiNode.Sized sized, Space space) {
        Sizing height = fillsHeight(sized) ? space.tall : Sizing.content();
        return UIContainers.verticalFlow(Sizing.fixed(sized.width()), height)
                .child(create(sized.content(), Space.COLUMN));
    }

    private UIComponent createSlot(UiNode.Slot slot, Space space) {
        boolean flexible = isFlexible(slot);
        Sizing width = flexible ? space.wide : Sizing.content();
        // Something that fills its parent cannot sit in one that is as wide as its content
        Space inner = flexible ? Space.COLUMN : Space.CONTENT;
        Sizing height = fillsHeight(slot) ? space.tall : Sizing.content();
        FlowLayout container = UIContainers.verticalFlow(width, height);
        container.child(create(slot.content(), inner));
        slots.put(slot.id(), new Slot(container, inner));
        return container;
    }

    private UIComponent createChoice(UiNode.Choice choice) {
        return createChoice(choice.id(), choice.options(), choice.selected(), List.of());
    }

    private UIComponent createPicker(UiNode.Picker picker) {
        List<Supplier<UIComponent>> stars = picker.options().stream()
                .<Supplier<UIComponent>>map(option -> () -> createStar(picker, option))
                .toList();
        FlatButton choice = createChoice(picker.id(), picker.names(), picker.selected(), stars);
        FlatButton add = new FlatButton(
                theme, Look.NORMAL, Component.literal("+"), ignored -> handler.onClick(picker.add())
        );
        add.id(picker.add());
        add.tooltip(textConverter.apply(picker.addHint()));
        FlatButton.join(choice, add);
        return UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).child(choice).child(add).gap(1);
    }

    private UIComponent createStar(UiNode.Picker picker, UiNode.Picker.Option option) {
        int size = Minecraft.getInstance().font.lineHeight + OPTION_MARGINS.vertical();
        Star star = new Star(
                theme, size, option.favorite(), () -> handler.onChange(picker.favorite(), option.name())
        );
        return star.id(picker.favorite() + ":" + option.name());
    }

    /** @param stars in front of the options, or empty */
    private FlatButton createChoice(
            String id,
            List<String> options,
            String selected,
            List<Supplier<UIComponent>> stars
    ) {
        ChoiceButton choice = new ChoiceButton(
                theme, options, selected, button -> openOptions(id, options, stars, button)
        );
        choice.id(id);
        return choice;
    }

    private void openOptions(
            String id,
            List<String> options,
            List<Supplier<UIComponent>> stars,
            ButtonComponent button
    ) {
        String selected = button.getMessage().getString();
        DropdownComponent.openContextMenu(
                screen, root, FlowLayout::child, button.x(), button.y() + button.height() + 1,
                menu -> {
                    menu.surface(theme.menu());
                    options.forEach(option -> menu.button(optionText(option, selected), opened -> {
                        button.setMessage(Component.literal(option));
                        // The menu is still handling this click, so it may only disappear afterwards
                        root.queue(() -> root.removeChild(opened));
                        handler.onChange(id, option);
                    }));
                    FlowLayout rows = (FlowLayout) menu.children().getFirst();
                    rows.padding(Insets.of(2));
                    rows.children().forEach(option -> option.margins(OPTION_MARGINS));
                    if (!stars.isEmpty() || options.size() > VISIBLE_OPTIONS) arrange(rows, options, stars);
                }
        );
    }

    /** Adds the stars, and scrolls if the menu would not fit on the screen. */
    private void arrange(FlowLayout menu, List<String> options, List<Supplier<UIComponent>> stars) {
        Font font = Minecraft.getInstance().font;
        int width = options.stream().mapToInt(font::width).max().orElse(0);
        boolean scrolls = options.size() > VISIBLE_OPTIONS;
        FlowLayout list = scrolls ? UIContainers.verticalFlow(Sizing.content(), Sizing.content()) : menu;
        List<UIComponent> entries = List.copyOf(menu.children());
        menu.clearChildren();
        for (int index = 0; index < entries.size(); index++) {
            // The menu only widens what is directly in it
            UIComponent entry = entries.get(index).horizontalSizing(Sizing.fixed(width));
            list.child(stars.isEmpty() ? entry : withStar(stars.get(index).get(), entry));
        }
        if (!scrolls) return;

        list.padding(Insets.right(theme.scrollbarWidth()));
        int rowHeight = font.lineHeight + OPTION_MARGINS.vertical();
        menu.child(UIContainers.verticalScroll(Sizing.content(), Sizing.fixed(VISIBLE_OPTIONS * rowHeight), list)
                .scrollbar(theme.scrollbar())
                .scrollbarThiccness(theme.scrollbarWidth()));
    }

    private UIComponent withStar(UIComponent star, UIComponent entry) {
        return UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).child(star).child(entry);
    }

    private Component optionText(String option, String selected) {
        int color = option.equals(selected) ? theme.look().accent() : Palette.TEXT;
        return Component.literal(option).withColor(color & 0xFFFFFF);
    }

    private UIComponent createGroup(UiNode.Group group, Space space) {
        boolean row = group.direction() == Direction.ROW;
        Sizing height = fillsHeight(group) ? space.tall : Sizing.content();
        if (!group.scrollable()) return createFlow(group, space.wide, height, row ? rowSpace(group) : Space.COLUMN);

        if (row) {
            FlowLayout content = createFlow(group, Sizing.content(), Sizing.content(), Space.UNBOUNDED);
            return UIContainers.horizontalScroll(space.wide, Sizing.content(), content);
        }

        Space inner = new Space(Sizing.fill(100), Sizing.fixed(UNBOUNDED_SIZE));
        FlowLayout content = createFlow(group, Sizing.fill(100), Sizing.content(), inner);
        ScrollContainer<FlowLayout> scroll = UIContainers.verticalScroll(space.wide, height, content);
        content.padding(Insets.right(theme.scrollbarWidth() + SCROLLBAR_GAP));
        return scroll.scrollbar(theme.scrollbar()).scrollbarThiccness(theme.scrollbarWidth());
    }

    private FlowLayout createFlow(UiNode.Group group, Sizing width, Sizing height, Space childSpace) {
        boolean row = group.direction() == Direction.ROW;
        FlowLayout flow = row ? UIContainers.horizontalFlow(width, height) : UIContainers.verticalFlow(width, height);
        group.children().forEach(child -> flow.child(create(child, childSpace)));
        if (row) flow.verticalAlignment(VerticalAlignment.CENTER);
        flow.gap(group.children().stream().anyMatch(this::isDense) ? PAGE_GAP : row ? ROW_GAP : GAP);
        return flow;
    }

    /** Elements without a natural width share what buttons and toggles leave free. */
    private Space rowSpace(UiNode.Group group) {
        long flexible = group.children().stream().filter(this::isFlexible).count();
        return new Space(Sizing.expand((int) (100 / Math.max(1, flexible))), Sizing.fill(100));
    }

    /** Lines that belong together stay close to each other. */
    private boolean isDense(UiNode node) {
        if (node instanceof UiNode.Slot slot) return isDense(slot.content());
        return node instanceof UiNode.Entry || node instanceof UiNode.Button button
                && (button.look() == Look.PAGE || button.look() == Look.OPEN_PAGE);
    }

    private boolean isFlexible(UiNode node) {
        if (node instanceof UiNode.Slot slot) return isFlexible(slot.content());
        if (node instanceof UiNode.Card || node instanceof UiNode.Entry) return true;
        return node instanceof UiNode.Label || node instanceof UiNode.TextInput
                || node instanceof UiNode.Group group && !group.children().isEmpty();
    }

    private boolean fillsHeight(UiNode node) {
        if (node instanceof UiNode.Slot slot) return fillsHeight(slot.content());
        if (node instanceof UiNode.Sized sized) return fillsHeight(sized.content());
        if (!(node instanceof UiNode.Group group)) return false;
        if (group.scrollable()) return group.direction() == Direction.COLUMN;
        return group.children().stream().anyMatch(this::fillsHeight);
    }

    private record Slot(FlowLayout container, Space space) {

    }

    /** How children take up the room of their parent. */
    private record Space(Sizing wide, Sizing tall) {

        private static final Space COLUMN = new Space(Sizing.fill(100), Sizing.expand());
        /** Next to something without a width. */
        private static final Space ENTRY = new Space(Sizing.expand(), Sizing.content());
        private static final Space CONTENT = new Space(Sizing.content(), Sizing.content());
        private static final Space UNBOUNDED = new Space(Sizing.fixed(UNBOUNDED_SIZE), Sizing.fixed(UNBOUNDED_SIZE));

    }

}
