package com.arematics.advancedchat.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.app.AdvancedChat;
import com.mojang.blaze3d.platform.InputConstants;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.core.UIComponent;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Opens a described screen and uses every kind of element with mouse and keyboard. */
class UiCheck implements UiHandler {

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;
    private final List<String> events = new ArrayList<>();

    UiCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run(String place) {
        context.runOnClient(mc -> chat.screens().open(ChatText.of("Example"), example(), this));
        pointer.waitFor("save");

        pointer.click("save");
        expect(place + " button", "click save");
        pointer.click("sound");
        expect(place + " toggle", "sound=true");

        pointer.click("name");
        // The clicks follow so quickly that Minecraft sees a double click and selects the word
        context.getInput().pressKey(InputConstants.KEY_END);
        context.getInput().typeChars("ö");
        context.waitTick();
        expect(place + " text input keeps a long value", "name=" + "a".repeat(40) + "ö");

        pointer.chooseLastOption("color");
        expect(place + " choice", "color=blue");

        Checks.check(place + " list stays inside the panel", context.computeOnClient(mc -> {
            UIComponent list = pointer.find("entry-0").parent().parent();
            return list.height() > 20 && list.y() + list.height() <= mc.getWindow().getGuiScaledHeight() * 0.95;
        }));
        int before = context.computeOnClient(mc -> pointer.find("entry-0").y());
        pointer.moveTo("entry-0");
        context.getInput().scroll(-3);
        context.waitFor(mc -> pointer.find("entry-0").y() < before);
        Checks.passed(place + " list scrolls");

        context.takeScreenshot("ui-" + place);
        context.getInput().resizeWindow(1200, 900);
        context.waitTick();
        context.takeScreenshot("ui-" + place + "-resized");
        pointer.click("save");
        expect(place + " works after a resize", "click save");
        context.getInput().resizeWindow(854, 480);

        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> !(mc.gui.screen() instanceof BaseOwoScreen<?>));
        Checks.passed(place + " escape closes");
    }

    @Override
    public void onClick(String id) {
        events.add("click " + id);
    }

    @Override
    public void onChange(String id, String value) {
        events.add(id + "=" + value);
    }

    private UiNode example() {
        ChatText entry = ChatText.of("Entry ", TextStyle.EMPTY.withColor(0xFFAA00));
        List<UiNode> entries = IntStream.range(0, 30)
                .<UiNode>mapToObj(index -> new UiNode.Button("entry-" + index, entry.append(ChatText.of("" + index))))
                .toList();

        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Label(ChatText.of("A long description that has to wrap inside the panel. ".repeat(3))),
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.TextInput("name", "a".repeat(40), 64, "Name"),
                        new UiNode.Choice("color", List.of("red", "green", "blue"), "red"),
                        new UiNode.Button("save", ChatText.of("Save"))
                )),
                new UiNode.Toggle("sound", ChatText.of("Sound"), false),
                new UiNode.Group(Direction.COLUMN, true, entries)
        ));
    }

    private void expect(String name, String event) {
        Checks.equal(name, List.of(event), context.computeOnClient(mc -> List.copyOf(events)));
        context.runOnClient(mc -> events.clear());
    }

}
