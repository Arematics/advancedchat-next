package com.arematics.advancedchat.ui;

import java.util.function.Function;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.CheckboxComponent;
import io.wispforest.owo.ui.component.DropdownComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** Turns a tree of {@link UiNode}s into owo-ui components. Component ids equal the node ids. */
class UiNodeComponents {

    static final int GAP = 4;

    /** Size of elements that would fill their parent, but sit in a scrolling one without a limit. */
    private static final int UNBOUNDED_SIZE = 150;

    private final Screen screen;
    private final FlowLayout root;
    private final UiHandler handler;
    private final Function<ChatText, Component> textConverter;

    UiNodeComponents(
            @NotNull Screen screen,
            @NotNull FlowLayout root,
            @NotNull UiHandler handler,
            @NotNull Function<ChatText, Component> textConverter
    ) {
        this.screen = screen;
        this.root = root;
        this.handler = handler;
        this.textConverter = textConverter;
    }

    @NotNull UIComponent createRoot(@NotNull UiNode node) {
        return create(node, new Space(Sizing.fill(100), Sizing.expand()));
    }

    private UIComponent create(UiNode node, Space space) {
        return switch (node) {
            case UiNode.Label label -> UIComponents.label(textConverter.apply(label.text()))
                    .horizontalSizing(space.wide);
            case UiNode.Button button -> UIComponents.button(
                    textConverter.apply(button.text()),
                    ignored -> handler.onClick(button.id())
            ).id(button.id());
            case UiNode.TextInput input -> createInput(input, space);
            case UiNode.Toggle toggle -> createToggle(toggle);
            case UiNode.Choice choice -> createChoice(choice);
            case UiNode.Group group -> createGroup(group, space);
        };
    }

    private UIComponent createInput(UiNode.TextInput input, Space space) {
        TextBoxComponent box = UIComponents.textBox(space.wide);
        // The limit has to be known first, otherwise a longer value is cut to the default length
        box.setMaxLength(input.maxLength());
        box.text(input.value());
        box.onChanged().subscribe(value -> handler.onChange(input.id(), value));
        return box.id(input.id());
    }

    private UIComponent createToggle(UiNode.Toggle toggle) {
        CheckboxComponent checkbox = UIComponents.checkbox(textConverter.apply(toggle.text()));
        checkbox.checked(toggle.value());
        checkbox.onChanged(value -> handler.onChange(toggle.id(), value.toString()));
        return checkbox.id(toggle.id());
    }

    private UIComponent createChoice(UiNode.Choice choice) {
        return UIComponents.button(Component.literal(choice.selected()), button -> openOptions(choice, button))
                .id(choice.id());
    }

    private void openOptions(UiNode.Choice choice, ButtonComponent button) {
        DropdownComponent.openContextMenu(
                screen, root, FlowLayout::child, button.x(), button.y() + button.height(),
                menu -> choice.options().forEach(option -> menu.button(Component.literal(option), opened -> {
                    button.setMessage(Component.literal(option));
                    // The menu is still handling this click, so it may only disappear afterwards
                    root.queue(() -> root.removeChild(opened));
                    handler.onChange(choice.id(), option);
                }))
        );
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
        return scroll.scrollbarThiccness(3);
    }

    private FlowLayout createFlow(UiNode.Group group, Sizing width, Sizing height, Space childSpace) {
        boolean row = group.direction() == Direction.ROW;
        FlowLayout flow = row ? UIContainers.horizontalFlow(width, height) : UIContainers.verticalFlow(width, height);
        group.children().forEach(child -> flow.child(create(child, childSpace)));
        if (row) flow.verticalAlignment(VerticalAlignment.CENTER);
        flow.gap(GAP);
        return flow;
    }

    /** Elements without a natural width share what buttons and toggles leave free. */
    private Space rowSpace(UiNode.Group group) {
        long flexible = group.children().stream().filter(this::isFlexible).count();
        return new Space(Sizing.expand((int) (100 / Math.max(1, flexible))), Sizing.fill(100));
    }

    private boolean isFlexible(UiNode node) {
        return node instanceof UiNode.Label || node instanceof UiNode.TextInput || node instanceof UiNode.Group;
    }

    private boolean fillsHeight(UiNode node) {
        if (!(node instanceof UiNode.Group group)) return false;
        if (group.scrollable()) return group.direction() == Direction.COLUMN;
        return group.children().stream().anyMatch(this::fillsHeight);
    }

    /** How children take up the room of their parent. */
    private record Space(Sizing wide, Sizing tall) {

        private static final Space COLUMN = new Space(Sizing.fill(100), Sizing.expand());
        private static final Space UNBOUNDED = new Space(Sizing.fixed(UNBOUNDED_SIZE), Sizing.fixed(UNBOUNDED_SIZE));

    }

}
