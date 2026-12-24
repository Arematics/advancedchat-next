package com.arematics.advancedchat.ui.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.ui.Cursor;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.FakeCanvas;
import com.arematics.advancedchat.ui.FakePlatform;
import com.arematics.advancedchat.ui.KeyPress.Key;
import com.arematics.advancedchat.ui.Pen;
import com.arematics.advancedchat.ui.Scroll;
import com.arematics.advancedchat.ui.control.EntryRow;
import com.arematics.advancedchat.ui.control.Option;
import com.arematics.advancedchat.ui.control.StepSlider;
import org.junit.jupiter.api.Test;

class NodeViewTest implements UiHandler {

    private final FakePlatform platform = new FakePlatform();
    private final List<String> events = new ArrayList<>();
    private NodeView view;
    private Pen pen;

    @Test
    void reportsPressesAndChanges() {
        open(column(
                new UiNode.Button("save", ChatText.of("Save")),
                new UiNode.Toggle("sound", ChatText.of("Sound"), false),
                new UiNode.TextInput("name", "a", 64, "Name")
        ));
        assertEquals(List.of(), events);

        pen.click("save");
        pen.click("sound");
        pen.click("sound");
        pen.click("name");
        pen.type("b");

        assertEquals(List.of("click save", "sound=true", "sound=false", "name=ab"), events);
        assertEquals(3, platform.clicks);
    }

    @Test
    void choosesFromAMenuThatClosesAgain() {
        open(new UiNode.Choice("color", List.of("red", "green", "blue"), "red"));
        pen.click("color");
        assertEquals(List.of("red", "green", "blue"), options().stream().map(Option::name).toList());

        pen.click(options().getLast());
        assertEquals(List.of("color=blue"), events);
        assertNull(view.root().menu());
        assertTrue(pen.draw().texts.contains("blue"));
    }

    @Test
    void aClickBesideAMenuClosesItAndStillCounts() {
        open(column(
                new UiNode.Choice("color", List.of("red", "green"), "red"),
                new UiNode.Drawing(80, (canvas, width, height) -> { }),
                new UiNode.Button("save", ChatText.of("Save"))
        ));
        pen.click("color");
        pen.click("save");

        assertEquals(List.of("click save"), events);
        assertNull(view.root().menu());
    }

    @Test
    void aMenuCatchesClicksThatHitNoOption() {
        open(column(
                new UiNode.Choice("color", List.of("red", "green"), "red"),
                new UiNode.Button("save", ChatText.of("Save"))
        ));
        pen.click("color");
        Element menu = view.root().menu();
        pen.press(menu.x() + 1, menu.y() + 1);

        assertEquals(List.of(), events);
        assertNotNull(view.root().menu());
    }

    @Test
    void longMenusScrollAndStayOnTheScreen() {
        open(new UiNode.Choice("size", IntStream.range(0, 40).mapToObj(Integer::toString).toList(), "3"));
        pen.click("size");

        Element menu = view.root().menu();
        assertEquals(5 * 17 + 4, menu.height());
        assertTrue(menu.bottom() <= 240 && menu.right() <= 427);
    }

    @Test
    void starsKeepTheMenuOpen() {
        open(new UiNode.Picker("profile", List.of(
                new UiNode.Picker.Option("One", true), new UiNode.Picker.Option("Two", false)
        ), "One", "favorite", "add", ChatText.of("New profile")));
        pen.click("profile");
        pen.click("favorite:Two");
        assertEquals(List.of("favorite=Two"), events);
        assertNotNull(view.root().menu());

        Element add = pen.find("add");
        pen.draw(add.x() + 1, add.y() + 1);
        assertEquals(List.of("New profile"), platform.tooltips);
    }

    @Test
    void textInputContinuesAfterAnotherScreenWasOpen() {
        open(new UiNode.TextInput("name", "", 10, ""));
        pen.click("name");

        view.root().setActive(false);
        assertFalse(platform.typesText);
        view.root().setActive(true);
        assertTrue(platform.typesText);
        assertTrue(view.root().isTyping());
    }

    @Test
    void arrowKeysMoveALongSliderFaster() {
        open(new UiNode.Slider("size", 0, 1000, 10, 500));
        Element slider = pen.find("size");
        pen.click("size");
        int before = ((StepSlider) slider).value();
        pen.key(Key.RIGHT);

        assertEquals("size=" + (before + 50), events.getLast());
    }

    @Test
    void sliderGoesInSteps() {
        open(new UiNode.Slider("size", 10, 50, 10, 20));
        Element slider = pen.find("size");
        assertTrue(pen.draw().texts.contains("20"));

        pen.drag(slider.x() + 22, slider.y() + 5, slider.right() + 50, slider.y() + 5);
        assertEquals(List.of("size=50"), events);
        pen.key(Key.LEFT);
        assertEquals("size=40", events.getLast());
    }

    @Test
    void colorsCanBeTypedAndPicked() {
        open(new UiNode.ColorPicker("color", 0x112233));
        Element input = pen.find("color");
        int closed = input.height();
        pen.press(input.x() + 5, input.y() + 5);
        assertEquals(closed + 44, input.height());

        pen.press(input.x() + 65, input.bottom() - 39);
        pen.press(input.right() - 1, input.bottom() - 1);
        assertTrue(events.getFirst().matches("color=#[0-9A-F]{6}"));
        assertEquals(Cursor.MOVE, cursorAt(input.x() + 5, input.bottom() - 5));

        pen.press(input.x() + 5, input.y() + 5);
        assertEquals(closed, input.height());
    }

    @Test
    void listsScrollInsideThePanel() {
        List<UiNode> entries = IntStream.range(0, 30)
                .<UiNode>mapToObj(index -> new UiNode.Button("entry-" + index, ChatText.of("Entry " + index)))
                .toList();
        open(new UiNode.Group(Direction.COLUMN, true, entries));
        Element first = pen.find("entry-0");
        Scroll list = (Scroll) first.parent().parent();
        assertTrue(list.bottom() <= 230 - 8);

        int before = first.y();
        view.root().scrolled(first.x() + 2, first.y() + 2, -2);
        for (int frame = 0; frame < 60; frame++) pen.draw();
        assertEquals(before - 30, first.y(), 1);
        assertFalse(pen.draw().texts.contains("Entry 0"));

        pen.drag(list.right() - 1, list.y() + 5, list.right() - 1, list.bottom());
        Element last = pen.find("entry-29");
        assertTrue(last.bottom() <= list.bottom() + 1);
        assertEquals(List.of(), events);
    }

    @Test
    void replacesTheContentOfASlotAndForgetsItsFocus() {
        open(column(
                new UiNode.Slot("slot", new UiNode.TextInput("old", "", 10, "")),
                new UiNode.Button("save", ChatText.of("Save"))
        ));
        pen.click("old");
        view.replace("slot", column(
                new UiNode.Drawing(50, (canvas, width, height) -> { }), new UiNode.Toggle("new", ChatText.EMPTY, true)
        ));
        int before = pen.find("save").y();

        assertNull(pen.find("old"));
        assertNotNull(pen.find("new"));
        assertNull(view.root().focused());
        view.replace("slot", new UiNode.Label(ChatText.of("x")));
        assertTrue(pen.find("save").y() < before);
    }

    @Test
    void theKeyboardReachesEverything() {
        open(column(new UiNode.Toggle("one", ChatText.EMPTY, false), new UiNode.Button("two", ChatText.of("2"))));
        FakeCanvas unmarked = pen.draw();
        assertEquals(List.of(), unmarked.outlines);

        pen.key(Key.TAB);
        pen.key(Key.TAB);
        pen.key(Key.SELECT);
        pen.key(Key.TAB);
        pen.key(Key.SELECT);
        pen.key(Key.TAB, true);
        pen.key(Key.SELECT);

        assertEquals(List.of("one=true", "click two", "one=false"), events);
        assertEquals(4, pen.draw().outlines.size());
    }

    @Test
    void smallPanelsFollowTheirPlace() {
        int[] left = {30};
        view = new NodeView(
                platform, name -> null, ChatText.of("Title"), new UiNode.Label(ChatText.of("Text")), this,
                () -> UiTheme.DEFAULT,
                (screenWidth, screenHeight, width, height) -> new PanelPlace.Position(left[0], 5),
                () -> events.add("close")
        );
        view.setScreen(427, 240);
        pen = new Pen(view.root());
        Element panel = view.root().children().getFirst();
        assertEquals(30, panel.x());
        assertEquals(212, panel.width());

        left[0] = 60;
        view.tick();
        view.root().settle();
        assertEquals(60, panel.x());
        pen.press(panel.right() - 15, panel.y() + 15);
        assertEquals(List.of("close"), events);
    }

    @Test
    void entriesExplainThemselvesExceptAboveTheirControls() {
        open(new UiNode.Entry(
                List.of(new UiNode.Label(ChatText.of("Volume")), new UiNode.Button("reset", ChatText.of("Reset"))),
                ChatText.of("How loud")
        ));
        Element button = pen.find("reset");

        assertTrue(pen.draw(button.x() - 30, button.y() + 5).texts.contains("How loud"));
        assertFalse(pen.draw(button.x() + 2, button.y() + 5).texts.contains("How loud"));
    }

    @Test
    void entriesHaveTheSameHeightAndDistance() {
        open(column(
                entry("Text", new UiNode.TextInput("text", "", 10, "")),
                new UiNode.Slot("nothing", new UiNode.Group(Direction.COLUMN, false, List.of())),
                entry("Toggle", new UiNode.Toggle("toggle", ChatText.EMPTY, true)),
                entry("Button", new UiNode.Button("button", ChatText.of("Open")))
        ));
        List<Element> rows = new ArrayList<>();
        view.root().visit(element -> {
            if (element instanceof EntryRow) rows.add(element);
        });

        assertEquals(List.of(24, 24, 24), rows.stream().map(Element::height).toList());
        assertEquals(rows.get(0).bottom() + 3, rows.get(1).y());
        assertEquals(rows.get(1).bottom() + 3, rows.get(2).y());
        assertEquals(rows.get(2).y() + 3, pen.find("button").y());
    }

    private static UiNode entry(String name, UiNode control) {
        return new UiNode.Entry(List.of(new UiNode.Label(ChatText.of(name)), control), ChatText.EMPTY);
    }

    private Cursor cursorAt(int x, int y) {
        pen.draw(x, y);
        return view.root().currentCursor();
    }

    private List<Option> options() {
        List<Option> found = new ArrayList<>();
        view.root().visit(element -> {
            if (element instanceof Option option) found.add(option);
        });
        return found;
    }

    private void open(UiNode content) {
        view = new NodeView(
                platform, name -> null, ChatText.of("Title"), content, this, () -> UiTheme.DEFAULT, null,
                () -> events.add("close")
        );
        view.setScreen(427, 240);
        pen = new Pen(view.root());
    }

    private static UiNode column(UiNode... children) {
        return new UiNode.Group(Direction.COLUMN, false, List.of(children));
    }

    @Override
    public void onClick(String id) {
        events.add("click " + id);
    }

    @Override
    public void onChange(String id, String value) {
        events.add(id + "=" + value);
    }

}
