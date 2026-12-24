package com.arematics.advancedchat.ui.screen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Flow;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Root;
import com.arematics.advancedchat.ui.Scroll;
import com.arematics.advancedchat.ui.TextBox;
import com.arematics.advancedchat.ui.control.ChoiceButton;
import com.arematics.advancedchat.ui.control.ColorInput;
import com.arematics.advancedchat.ui.control.DrawingElement;
import com.arematics.advancedchat.ui.control.EntryRow;
import com.arematics.advancedchat.ui.control.FlatButton;
import com.arematics.advancedchat.ui.control.Label;
import com.arematics.advancedchat.ui.control.OptionMenu;
import com.arematics.advancedchat.ui.control.StepSlider;
import com.arematics.advancedchat.ui.control.Switch;
import com.arematics.advancedchat.ui.control.TextField;
import com.arematics.advancedchat.ui.control.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Turns the description of a screen into elements. */
class NodeBuilder {

    static final int GAP = 4;
    static final int SECTION_GAP = 6;

    private static final int ROW_GAP = 6;
    private static final int UNBOUNDED_SIZE = 150;
    private static final int SLIDER_WIDTH = 80;
    private static final int PAGE_GAP = 2;
    private static final int ENTRY_GAP = 3;
    private static final Insets CONTROL_MARGINS = new Insets(ENTRY_GAP, ENTRY_GAP, 0, 0);
    private static final Insets ENTRY_TEXT_MARGINS = new Insets(3, 3, 0, 0);
    private static final int SCROLLBAR_GAP = 3;
    private static final Insets CARD_PADDING = new Insets(5, 5, 8, 8);

    private final Map<String, Slot> slots = new HashMap<>();
    private final Root root;
    private final UiHandler handler;
    private final Symbols symbols;
    private final Theme theme;

    NodeBuilder(@NotNull Root root, @NotNull UiHandler handler, @NotNull Symbols symbols, @NotNull Theme theme) {
        this.root = root;
        this.handler = handler;
        this.symbols = symbols;
        this.theme = theme;
    }

    @NotNull Element createRoot(@NotNull UiNode node) {
        return create(node, new Space(Length.fill(100), Length.expand(100)));
    }

    void replace(@NotNull String id, @NotNull UiNode content) {
        Slot slot = slots.get(id);
        if (slot == null) return;

        Element replacement = create(content, slot.space);
        slot.container.clear();
        slot.container.add(replacement);
    }

    private Element create(UiNode node, Space space) {
        return switch (node) {
            case UiNode.Label label -> new Label(theme.platform(), withSymbols(label.text()), space.wide);
            case UiNode.Button button -> withId(button.id(), new FlatButton(
                    theme, button.look(), button.text(), () -> handler.onClick(button.id())
            ));
            case UiNode.TextInput input -> createInput(input, space);
            case UiNode.Toggle toggle -> withId(toggle.id(), new Switch(
                    theme, toggle.text(), toggle.value(), on -> handler.onChange(toggle.id(), Boolean.toString(on))
            ));
            case UiNode.Choice choice -> createChoice(choice.id(), choice.options(), choice.selected(), null);
            case UiNode.Picker picker -> createPicker(picker);
            case UiNode.Slider slider -> createSlider(slider);
            case UiNode.ColorPicker picker -> withId(picker.id(), new ColorInput(
                    theme, picker.rgb(), rgb -> handler.onChange(picker.id(), String.format("#%06X", rgb))
            ));
            case UiNode.Drawing drawing ->
                    new DrawingElement(drawing.painter(), space.wide, Length.fixed(drawing.height()));
            case UiNode.Entry entry -> createEntry(entry, space);
            case UiNode.Card card -> createCard(card, space);
            case UiNode.Sized sized -> createSized(sized, space);
            case UiNode.Slot slot -> createSlot(slot, space);
            case UiNode.Group group -> createGroup(group, space);
        };
    }

    private Element withId(String id, Element element) {
        element.setId(id);
        return element;
    }

    private Flow column(Length wide, Length tall) {
        return new Flow(Direction.COLUMN, wide, tall, 0);
    }

    private Flow row() {
        return new Flow(Direction.ROW, Length.content(), Length.content(), 0);
    }

    private ChatText withSymbols(ChatText text) {
        return new ChatText(text.spans().stream()
                .flatMap(span -> symbols.show(span.content(), span.style()).spans().stream())
                .toList());
    }

    private Element createInput(UiNode.TextInput input, Space space) {
        TextField field = new TextField(theme, Length.fill(100), input.value(), new TextBox.Setup(
                input.maxLength(), input.hint(), input.symbols(), text -> handler.onChange(input.id(), text)
        ));
        field.setId(input.id());
        Flow box = column(space.wide, Length.content()).add(field);
        box.setPadding(Insets.right(1));
        return box;
    }

    private Element createSlider(UiNode.Slider slider) {
        StepSlider element = new StepSlider(
                theme, SLIDER_WIDTH, slider.min(), slider.max(), slider.step(), slider.value(),
                value -> handler.onChange(slider.id(), Integer.toString(value))
        );
        element.setId(slider.id());
        return row()
                .add(column(Length.fixed(StepSlider.valueWidth(theme, slider.max())), Length.fixed(0)))
                .add(element);
    }

    private Element createEntry(UiNode.Entry entry, Space space) {
        UiNode.Group row = new UiNode.Group(Direction.ROW, false, entry.content());
        Flow content = createFlow(row, Length.expand(100), Length.content(), rowSpace(row));
        content.children().stream()
                .filter(Label.class::isInstance)
                .forEach(label -> label.setMargins(ENTRY_TEXT_MARGINS));
        return new EntryRow(theme, space.wide, content, withSymbols(entry.hint()));
    }

    private Element createSized(UiNode.Sized sized, Space space) {
        return column(Length.fixed(sized.width()), fillsHeight(sized) ? space.tall : Length.content())
                .add(create(sized.content(), Space.COLUMN));
    }

    private Element createCard(UiNode.Card card, Space space) {
        Flow box = column(space.wide, Length.content()).add(create(card.content(), Space.COLUMN));
        box.setPadding(CARD_PADDING);
        box.setBackground(theme.card());
        return box;
    }

    private Element createSlot(UiNode.Slot slot, Space space) {
        boolean flexible = isFlexible(slot);
        Space inner = flexible ? Space.COLUMN : Space.CONTENT;
        Flow container = column(
                flexible ? space.wide : Length.content(), fillsHeight(slot) ? space.tall : Length.content()
        );
        slots.put(slot.id(), new Slot(container, inner));
        return container.add(create(slot.content(), inner));
    }

    private Element createPicker(UiNode.Picker picker) {
        OptionMenu.Stars stars = new OptionMenu.Stars(
                picker.favorite(),
                name -> picker.options().contains(new UiNode.Picker.Option(name, true)),
                name -> handler.onChange(picker.favorite(), name)
        );
        FlatButton choice = createChoice(picker.id(), picker.names(), picker.selected(), stars);
        FlatButton add = new FlatButton(theme, Look.NORMAL, ChatText.of("+"), () -> handler.onClick(picker.add()));
        add.setId(picker.add());
        add.setTooltip(picker.addHint());
        FlatButton.join(choice, add);
        return new Flow(Direction.ROW, Length.content(), Length.content(), 1).add(choice).add(add);
    }

    private FlatButton createChoice(
            String id,
            List<String> options,
            String selected,
            @Nullable OptionMenu.Stars stars
    ) {
        ChoiceButton choice = new ChoiceButton(
                theme, options, selected, button -> openMenu(id, options, stars, button)
        );
        choice.setId(id);
        return choice;
    }

    private void openMenu(String id, List<String> options, @Nullable OptionMenu.Stars stars, ChoiceButton button) {
        OptionMenu menu = new OptionMenu(theme, options, button.selected(), stars, option -> {
            button.select(option);
            root.queue(root::closeMenu);
            handler.onChange(id, option);
        });
        root.queue(() -> root.openMenu(menu, button.x(), button.bottom() + 1));
    }

    private Element createGroup(UiNode.Group group, Space space) {
        boolean row = group.direction() == Direction.ROW;
        Length height = fillsHeight(group) ? space.tall : Length.content();
        if (!group.scrollable()) return createFlow(group, space.wide, height, row ? rowSpace(group) : Space.COLUMN);

        if (row) {
            Flow content = createFlow(group, Length.content(), Length.content(), Space.UNBOUNDED);
            return new Scroll(Direction.ROW, space.wide, Length.content(), content, 0, (canvas, x, y, w, h) -> { });
        }

        Space inner = new Space(Length.fill(100), Length.fixed(UNBOUNDED_SIZE));
        Flow content = createFlow(group, Length.fill(100), Length.content(), inner);
        content.setPadding(Insets.right(Theme.SCROLLBAR_WIDTH + SCROLLBAR_GAP));
        return new Scroll(
                Direction.COLUMN, space.wide, height, content, Theme.SCROLLBAR_WIDTH, theme.scrollbar()
        );
    }

    private Flow createFlow(UiNode.Group group, Length width, Length height, Space childSpace) {
        boolean hasEntries = group.children().stream().anyMatch(this::isEntry);
        Flow flow = new Flow(group.direction(), width, height, gap(group, hasEntries));
        for (UiNode child : group.children()) {
            Element element = create(child, childSpace);
            if (hasEntries && isControl(child)) element.setMargins(CONTROL_MARGINS);
            flow.add(element);
        }
        return flow;
    }

    private int gap(UiNode.Group group, boolean hasEntries) {
        if (hasEntries) return ENTRY_GAP;
        if (group.children().stream().anyMatch(this::isPage)) return PAGE_GAP;
        if (group.direction() == Direction.ROW) return ROW_GAP;
        return group.children().stream().anyMatch(this::fillsHeight) ? SECTION_GAP : GAP;
    }

    private Space rowSpace(UiNode.Group group) {
        long flexible = group.children().stream().filter(this::isFlexible).count();
        return new Space(Length.expand((int) (100 / Math.max(1, flexible))), Length.fill(100));
    }

    private boolean isEntry(UiNode node) {
        if (node instanceof UiNode.Slot slot) return isEntry(slot.content());
        return node instanceof UiNode.Entry;
    }

    private boolean isControl(UiNode node) {
        return node instanceof UiNode.Group || node instanceof UiNode.Button;
    }

    private boolean isPage(UiNode node) {
        return node instanceof UiNode.Button button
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

    private record Slot(@NotNull Flow container, @NotNull Space space) {

    }

    private record Space(@NotNull Length wide, @NotNull Length tall) {

        private static final Space COLUMN = new Space(Length.fill(100), Length.expand(100));
        private static final Space CONTENT = new Space(Length.content(), Length.content());
        private static final Space UNBOUNDED = new Space(
                Length.fixed(UNBOUNDED_SIZE), Length.fixed(UNBOUNDED_SIZE)
        );

    }

}
