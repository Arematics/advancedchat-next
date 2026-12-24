package com.arematics.advancedchat.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import org.junit.jupiter.api.Test;

class FlowTest {

    private final Root root = new Root(new FakePlatform(), (screenWidth, screenHeight, width, height) ->
            new PanelPlace.Position(10, 20));

    @Test
    void expandingElementsShareWhatIsLeft() {
        Element fixed = box(Length.fixed(30), Length.fixed(10));
        Element first = box(Length.expand(50), Length.fixed(10));
        Element second = box(Length.expand(50), Length.fixed(10));
        show(row(Length.fixed(100), Length.content(), 5).add(first).add(fixed).add(second));

        assertEquals("10,20 30x10", describe(first));
        assertEquals("45,20 30x10", describe(fixed));
        assertEquals("80,20 30x10", describe(second));
    }

    @Test
    void contentDecidesTheSize() {
        Flow flow = column(Length.content(), Length.content(), 4);
        flow.setPadding(new Insets(1, 2, 3, 4));
        Element wide = box(Length.fixed(50), Length.fixed(10));
        wide.setMargins(Insets.all(2));
        show(flow.add(wide).add(box(Length.fixed(20), Length.fixed(6))));

        assertEquals("10,20 61x27", describe(flow));
        assertEquals("15,23 50x10", describe(wide));
    }

    @Test
    void rowsCenterTheirElements() {
        Element small = box(Length.fixed(5), Length.fixed(7));
        show(row(Length.content(), Length.fixed(18), 0).add(small));

        assertEquals("10,26 5x7", describe(small));
    }

    @Test
    void fillIgnoresTheOthersButNotMargins() {
        Element filling = box(Length.fill(50), Length.fixed(5));
        filling.setMargins(Insets.all(1));
        show(column(Length.fixed(102), Length.fixed(50), 0).add(filling));

        assertEquals("11,21 50x5", describe(filling));
    }

    @Test
    void nothingIsLeftToExpand() {
        Element expanding = box(Length.fill(100), Length.expand(100));
        show(column(Length.fixed(10), Length.fixed(20), 3)
                .add(box(Length.fixed(1), Length.fixed(30))).add(expanding));

        assertEquals("10,53 10x0", describe(expanding));
    }

    @Test
    void changesMoveTheOthers() {
        Element upper = box(Length.fixed(10), Length.fixed(10));
        Element lower = box(Length.fixed(10), Length.fixed(10));
        Flow flow = column(Length.content(), Length.content(), 0).add(upper).add(lower);
        show(flow);
        upper.setSize(Length.fixed(10), Length.fixed(25));
        root.settle();
        assertEquals("10,45 10x10", describe(lower));

        flow.remove(upper);
        root.settle();
        assertEquals("10,20 10x10", describe(lower));
    }

    @Test
    void emptyElementsTakeNoRoomAndNoGap() {
        Element upper = box(Length.fixed(10), Length.fixed(10));
        Element lower = box(Length.fixed(10), Length.fixed(10));
        Flow slot = column(Length.fill(100), Length.content(), 0).add(column(Length.fill(100), Length.content(), 9));
        Flow flow = column(Length.fixed(50), Length.content(), 3).add(upper).add(slot).add(lower);
        show(flow);
        assertEquals("10,33 10x10", describe(lower));
        assertEquals(23, flow.height());

        slot.add(box(Length.fixed(10), Length.fixed(5)));
        root.settle();
        assertEquals("10,41 10x10", describe(lower));
    }

    private void show(Element content) {
        root.setContent(content);
        root.setScreen(200, 100);
        root.settle();
    }

    private static String describe(Element element) {
        return element.x() + "," + element.y() + " " + element.width() + "x" + element.height();
    }

    private static Flow row(Length wide, Length tall, int gap) {
        return new Flow(Direction.ROW, wide, tall, gap);
    }

    private static Flow column(Length wide, Length tall, int gap) {
        return new Flow(Direction.COLUMN, wide, tall, gap);
    }

    private static Element box(Length wide, Length tall) {
        return new Element(wide, tall) {

            @Override
            public void draw(Frame frame) {
            }

        };
    }

}
