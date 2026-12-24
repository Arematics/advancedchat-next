package com.arematics.advancedchat.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import com.arematics.advancedchat.platform.ui.NodeScreen;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Root;
import com.arematics.advancedchat.ui.Scroll;
import com.arematics.advancedchat.ui.control.Option;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;

class UiPointer {

    private static final int MAX_TURNS = 60;
    private static final int BESIDE = 60;

    private final ClientGameTestContext context;

    UiPointer(ClientGameTestContext context) {
        this.context = context;
    }

    void waitFor(String id) {
        context.waitFor(mc -> mc.gui.screen() instanceof NodeScreen && find(id) != null);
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

    void clickAt(String id, double x, double y) {
        int[] position = context.computeOnClient(mc -> point(find(id), x, y));
        clickAt(position);
    }

    void chooseLastOption(String id) {
        choose(id, () -> options().getLast());
    }

    void choose(String id, int position) {
        choose(id, () -> options().get(position));
    }

    void open(String id) {
        click(id);
        context.waitFor(mc -> root().menu() != null);
        context.waitTick();
    }

    private void choose(String id, Supplier<Element> option) {
        open(id);
        context.takeScreenshot("ui-choice-" + id.replace(':', '-'));
        if (context.computeOnClient(mc -> listAround(option.get())) != null) scrollTo(option);
        clickAt(context.computeOnClient(mc -> point(option.get(), 0.5, 0.5)));
        context.waitFor(mc -> root().menu() == null);
    }

    void scrollTo(String id) {
        scrollTo(() -> find(id));
    }

    private void scrollTo(Supplier<Element> element) {
        for (int turn = 0; turn < MAX_TURNS; turn++) {
            int direction = context.computeOnClient(mc -> directionTo(element.get()));
            if (direction == 0) {
                context.waitFor(mc -> Math.abs(listAround(element.get()).remainingWay()) < 1);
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

    void moveBeside(String id) {
        int[] position = context.computeOnClient(mc -> point(find(id), 0, 0.5));
        moveTo(new int[] {position[0] - BESIDE, position[1]});
    }

    Element find(String id) {
        List<Element> found = new ArrayList<>();
        root().visit(element -> {
            if (id.equals(element.id())) found.add(element);
        });
        return found.isEmpty() ? null : found.getFirst();
    }

    void clickAt(int[] position) {
        moveTo(position);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void moveTo(int[] position) {
        double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        context.getInput().setCursorPos(position[0] * scale, position[1] * scale);
        context.waitTick();
    }

    private int[] point(Element element, double x, double y) {
        return new int[] {element.x() + (int) (element.width() * x), element.y() + (int) (element.height() * y)};
    }

    private int directionTo(Element element) {
        Scroll list = listAround(element);
        double y = element.y() - list.remainingWay();
        if (y < list.y()) return 1;
        return y + element.height() > list.bottom() ? -1 : 0;
    }

    private Scroll listAround(Element element) {
        Element ancestor = element;
        while (ancestor != null && !(ancestor instanceof Scroll)) ancestor = ancestor.parent();
        return (Scroll) ancestor;
    }

    private List<Element> options() {
        List<Element> found = new ArrayList<>();
        root().visit(element -> {
            if (element instanceof Option) found.add(element);
        });
        return found;
    }

    private Root root() {
        return ((NodeScreen) Minecraft.getInstance().gui.screen()).root();
    }

}
