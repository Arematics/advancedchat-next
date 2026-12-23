package com.arematics.advancedchat.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.PanelPlace.Position;
import com.arematics.advancedchat.core.ColorCodes;
import com.arematics.advancedchat.core.Recorder;
import org.junit.jupiter.api.Test;

class FreezableChatTest {

    private static final ChatFrame CLOSED = new ChatFrame(
            400, 240, 0, 0, 1, new ChatArea(100, 200, 10, 9, 8, 1, 1, false)
    );

    private final FreezableChat chat = new FreezableChat(ChatLayoutTest.chat(Layout.of(LayoutTest.tab("mine"))));

    @Test
    void anExampleLooksOpenUntilItIsReleased() {
        chat.freeze(ChatLayoutTest.chat(Layout.of(LayoutTest.tab("example"))));
        // Only an open chat shows its tabs
        assertTrue(draw().contains("example"));

        chat.thaw();
        assertFalse(draw().contains("example"));
    }

    @Test
    void thePanelAvoidsTheWindows() {
        Layout top = Layout.of(LayoutTest.tab("example"));
        chat.freeze(ChatLayoutTest.chat(top));
        draw();
        assertEquals(new Position(100, 4), chat.find(400, 240, 200, 80));

        // Fills the upper left part
        chat.freeze(ChatLayoutTest.chat(top.detach("example", new Placement(0, 0, 180, 150))));
        assertEquals(new Position(196, 4), chat.find(400, 240, 200, 80));
    }

    @Test
    void samplesReachTheTabs() {
        SampleMessages samples = new SampleMessages((key, arguments) -> key, name -> null);
        ChatTab team = LayoutTest.tab("team").withMatch(TabMatch.CONTAINS).withText("[Team]");
        TabFilter filter = new TabFilter(team, (id, message) -> false);
        var found = samples.of(List.of(team), List.of()).stream().filter(filter).toList();
        assertEquals(1, found.size());
        assertEquals("Anna", found.getFirst().sender().name());
    }

    @Test
    void colorCodesOfExamplesDisappear() {
        var text = ColorCodes.read("&c[Team]&r Alex & &#00FF00Ben&");
        assertEquals("[Team] Alex & Ben&", text.plain());
        assertEquals(0xFF5555, text.spans().getFirst().style().color());
        assertEquals(TextStyle.EMPTY.withColor(0x00FF00), text.spans().getLast().style());
    }

    private List<String> draw() {
        Recorder canvas = new Recorder();
        chat.draw(canvas, CLOSED);
        return canvas.texts();
    }

}
