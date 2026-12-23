package com.arematics.advancedchat.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * Uses the screen with the setup of a server. Released versions up to 0.2.1 built their screens with owo-lib and do not
 * have the classes {@link UiPointer} needs, so it is only created for newer ones.
 */
class OfferScreen {

    private static final String ACCEPT = "accept";
    private static final String SCREEN = "NodeScreen";
    private static final String OLD_SCREEN = "UiNodeScreen";
    private static final String OLD_COMPONENTS = "io.wispforest.owo.ui.core.";

    private final ClientGameTestContext context;

    OfferScreen(ClientGameTestContext context) {
        this.context = context;
    }

    boolean isShown(Screen screen) {
        if (is(screen, OLD_SCREEN)) return oldButton(screen) != null;
        return is(screen, SCREEN) && new UiPointer(context).find(ACCEPT) != null;
    }

    boolean isOurs(Screen screen) {
        return is(screen, OLD_SCREEN) || is(screen, SCREEN);
    }

    void accept() {
        if (context.computeOnClient(mc -> is(mc.gui.screen(), SCREEN))) {
            new UiPointer(context).click(ACCEPT);
            return;
        }

        double[] center = context.computeOnClient(mc -> {
            Object button = oldButton(mc.gui.screen());
            double scale = mc.getWindow().getGuiScale();
            return new double[] {
                    (number(button, "x") + number(button, "width") / 2.0) * scale,
                    (number(button, "y") + number(button, "height") / 2.0) * scale
            };
        });
        context.getInput().setCursorPos(center[0], center[1]);
        context.waitTick();
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private static boolean is(Screen screen, String name) {
        return screen != null && screen.getClass().getSimpleName().equals(name);
    }

    private static Object oldButton(Screen screen) {
        GuiEventListener adapter = screen.getFocused();
        if (adapter == null) return null;

        try {
            Object root = adapter.getClass().getField("rootComponent").get(adapter);
            Class<?> type = Class.forName(OLD_COMPONENTS + "UIComponent");
            Class<?> parent = Class.forName(OLD_COMPONENTS + "ParentUIComponent");
            return parent.getMethod("childById", Class.class, String.class).invoke(root, type, ACCEPT);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Cannot read the old screen", exception);
        }
    }

    private static int number(Object button, String name) {
        try {
            return (int) Class.forName(OLD_COMPONENTS + "UIComponent").getMethod(name).invoke(button);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Cannot read the old screen", exception);
        }
    }

}
