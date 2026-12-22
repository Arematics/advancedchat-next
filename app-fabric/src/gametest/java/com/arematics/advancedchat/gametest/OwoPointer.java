package com.arematics.advancedchat.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Supplier;
import com.mojang.blaze3d.platform.InputConstants;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.DropdownComponent;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.ParentUIComponent;
import io.wispforest.owo.ui.core.UIComponent;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;

/** Finds and uses the elements of an open owo screen with the real mouse. */
class OwoPointer {

    private static final int MAX_TURNS = 60;
    private static final int BESIDE = 60;

    private final ClientGameTestContext context;

    OwoPointer(ClientGameTestContext context) {
        this.context = context;
    }

    void waitFor(String id) {
        context.waitFor(mc -> mc.gui.screen() instanceof BaseOwoScreen<?> && find(id) != null);
        context.waitTick();
    }

    void waitForNo(String id) {
        try {
            context.waitFor(mc -> find(id) == null);
        } catch (AssertionError error) {
            context.takeScreenshot("failed");
            throw error;
        }
        context.waitTick();
    }

    void click(String id) {
        clickAt(id, 0.5, 0.5);
    }

    /** @param x share of the width, from 0 to 1 */
    void clickAt(String id, double x, double y) {
        int[] position = context.computeOnClient(mc -> point(find(id), x, y));
        clickAt(position);
    }

    void chooseLastOption(String id) {
        choose(id, () -> options().getLast());
    }

    /** @param position of the option, starting with 0 */
    void choose(String id, int position) {
        choose(id, () -> options().get(position));
    }

    /** Shows the options of a choice. */
    void open(String id) {
        click(id);
        context.waitFor(mc -> dropdown() != null);
        context.waitTick();
    }

    private void choose(String id, Supplier<UIComponent> option) {
        open(id);
        context.takeScreenshot("ui-choice-" + id.replace(':', '-'));
        if (context.computeOnClient(mc -> listAround(option.get())) != null) scrollTo(option);
        clickAt(context.computeOnClient(mc -> point(option.get(), 0.5, 0.5)));
        context.waitFor(mc -> dropdown() == null);
    }

    /** Turns the mouse wheel until the element is completely visible. */
    void scrollTo(String id) {
        scrollTo(() -> find(id));
    }

    private void scrollTo(Supplier<UIComponent> element) {
        for (int turn = 0; turn < MAX_TURNS; turn++) {
            int direction = context.computeOnClient(mc -> directionTo(element.get()));
            if (direction == 0) {
                // A click while the list still glides would miss
                context.waitFor(mc -> Math.abs(remainingWay(listAround(element.get()))) < 1);
                context.waitTick();
                return;
            }

            int[] list = context.computeOnClient(mc -> point(listAround(element.get()), 0.01, 0.5));
            moveTo(list);
            context.getInput().scroll(direction);
            context.waitTick();
        }
        context.takeScreenshot("failed");
        throw new AssertionError("Cannot scroll to the element");
    }

    void moveTo(String id) {
        int[] position = context.computeOnClient(mc -> point(find(id), 0.5, 0.5));
        moveTo(position);
    }

    /** Points at the name in front of a control. */
    void moveBeside(String id) {
        int[] position = context.computeOnClient(mc -> point(find(id), 0, 0.5));
        moveTo(new int[] {position[0] - BESIDE, position[1]});
    }

    UIComponent find(String id) {
        return root().childById(UIComponent.class, id);
    }

    private void clickAt(int[] position) {
        moveTo(position);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void moveTo(int[] position) {
        double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        context.getInput().setCursorPos(position[0] * scale, position[1] * scale);
        context.waitTick();
    }

    private int[] point(UIComponent component, double x, double y) {
        return new int[] {
                component.x() + (int) (component.width() * x), component.y() + (int) (component.height() * y)
        };
    }

    /** @return where to turn the wheel, or 0 if the element is visible once the list stands still */
    private int directionTo(UIComponent element) {
        ScrollContainer<?> list = listAround(element);
        double y = element.y() - remainingWay(list);
        if (y < list.y()) return 1;
        return y + element.height() > list.y() + list.height() ? -1 : 0;
    }

    /** Lists glide to their new position. */
    private double remainingWay(ScrollContainer<?> list) {
        return position(list, "scrollOffset") - position(list, "currentScrollPosition");
    }

    private double position(ScrollContainer<?> list, String name) {
        try {
            Field field = ScrollContainer.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getDouble(list);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("owo changed how lists scroll", exception);
        }
    }

    /** @return null if it is in none */
    private ScrollContainer<?> listAround(UIComponent element) {
        UIComponent ancestor = element;
        while (ancestor != null && !(ancestor instanceof ScrollContainer<?>)) ancestor = ancestor.parent();
        return (ScrollContainer<?>) ancestor;
    }

    private DropdownComponent dropdown() {
        return root().children().stream()
                .filter(DropdownComponent.class::isInstance)
                .map(DropdownComponent.class::cast)
                .findFirst().orElse(null);
    }

    private List<UIComponent> options() {
        List<UIComponent> entries = ((ParentUIComponent) dropdown().children().getFirst()).children();
        // Long ones scroll
        if (!(entries.getFirst() instanceof ScrollContainer<?> list)) return entries;
        return ((ParentUIComponent) list.children().getFirst()).children();
    }

    private ParentUIComponent root() {
        GuiEventListener adapter = Minecraft.getInstance().gui.screen().getFocused();
        return ((OwoUIAdapter<?>) adapter).rootComponent;
    }

}
