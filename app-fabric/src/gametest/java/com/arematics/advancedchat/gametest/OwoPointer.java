package com.arematics.advancedchat.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.DropdownComponent;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.ParentUIComponent;
import io.wispforest.owo.ui.core.UIComponent;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;

/** Finds and uses the elements of an open owo screen with the real mouse. */
class OwoPointer {

    private final ClientGameTestContext context;

    OwoPointer(ClientGameTestContext context) {
        this.context = context;
    }

    void waitFor(String id) {
        context.waitFor(mc -> mc.gui.screen() instanceof BaseOwoScreen<?> && find(id) != null);
        context.waitTick();
    }

    void waitForNo(String id) {
        context.waitFor(mc -> find(id) == null);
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
        click(id);
        context.waitFor(mc -> dropdown() != null);
        context.takeScreenshot("ui-choice-" + id);
        clickAt(context.computeOnClient(mc -> point(lastOption(), 0.5, 0.5)));
        context.waitFor(mc -> dropdown() == null);
    }

    void moveTo(String id) {
        int[] position = context.computeOnClient(mc -> point(find(id), 0.5, 0.5));
        moveTo(position);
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

    private DropdownComponent dropdown() {
        return root().children().stream()
                .filter(DropdownComponent.class::isInstance)
                .map(DropdownComponent.class::cast)
                .findFirst().orElse(null);
    }

    private UIComponent lastOption() {
        ParentUIComponent entries = (ParentUIComponent) dropdown().children().getFirst();
        return entries.children().getLast();
    }

    private ParentUIComponent root() {
        GuiEventListener adapter = Minecraft.getInstance().gui.screen().getFocused();
        return ((OwoUIAdapter<?>) adapter).rootComponent;
    }

}
