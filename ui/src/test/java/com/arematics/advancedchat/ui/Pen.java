package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.platform.NativeHandle;

/** Uses a screen like a player. */
public class Pen {

    private static final NativeHandle EVENT = new NativeHandle() { };

    private final Root root;

    public Pen(Root root) {
        this.root = root;
    }

    public void click(String id) {
        click(find(id));
    }

    public void click(Element element) {
        press(element.x() + element.width() / 2.0, element.y() + element.height() / 2.0);
    }

    public void press(double x, double y) {
        root.pressed(new Press(x, y, true, false, EVENT));
        root.released(new Press(x, y, true, false, EVENT));
        root.settle();
    }

    public void drag(double fromX, double fromY, double toX, double toY) {
        root.pressed(new Press(fromX, fromY, true, false, EVENT));
        root.dragged(new Press(toX, toY, true, false, EVENT), toX - fromX, toY - fromY);
        root.released(new Press(toX, toY, true, false, EVENT));
        root.settle();
    }

    public boolean key(KeyPress.Key key) {
        return key(key, false);
    }

    public boolean key(KeyPress.Key key, boolean shift) {
        boolean used = root.keyPressed(new KeyPress(key, shift, false, false, EVENT));
        root.settle();
        return used;
    }

    public void type(String text) {
        root.typed(new FakePlatform.Typed(text));
        root.settle();
    }

    public FakeCanvas draw() {
        return draw(-1, -1);
    }

    public FakeCanvas draw(int mouseX, int mouseY) {
        FakeCanvas canvas = new FakeCanvas();
        root.drawFrame(canvas, mouseX, mouseY, 1);
        return canvas;
    }

    public Element find(String id) {
        root.settle();
        Element[] found = new Element[1];
        root.visit(element -> {
            if (id.equals(element.id())) found[0] = element;
        });
        return found[0];
    }

}
