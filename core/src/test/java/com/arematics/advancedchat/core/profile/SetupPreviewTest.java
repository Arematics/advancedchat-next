package com.arematics.advancedchat.core.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import com.arematics.advancedchat.api.platform.ChatArea;
import com.arematics.advancedchat.api.platform.ChatFrame;
import com.arematics.advancedchat.core.FixedWidth;
import com.arematics.advancedchat.core.Recorder;
import com.arematics.advancedchat.core.server.ConfigReader;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class SetupPreviewTest {

    private static final String SETUP = """
            {"id":"team","revision":"1","name":"Team","settings":{},
            "tabs":[{"id":"chat","name":"Team","match":"contains","text":"[Team]"}],
            "windows":[{"tabs":["chat"]}],
            "filters":[{"name":"Shop","condition":{"text":"shop"},"action":{"replacement":"hide"}}]%s}""";

    @Test
    void showsMadeUpMessagesInTheTabsOfTheServer() {
        List<String> texts = draw(read(""));

        assertTrue(texts.contains("Team"));
        // In the first window and in the one of the tab
        assertEquals(2, texts.stream().filter(text -> text.startsWith("[Team] Anna")).count());
        assertTrue(texts.stream().noneMatch(text -> text.contains("shop")));
    }

    @Test
    void messagesOfTheServerComeFirst() {
        List<String> texts = draw(read(",\"examples\":[\"&c[Team]&r Ben: Hello\"]"));

        assertEquals(2, texts.stream().filter("[Team] Ben: Hello"::equals).count());
        assertFalse(texts.stream().anyMatch(text -> text.contains("advancedchat.preview")));
    }

    @Test
    void mistakesInExamplesDoNotCostTheSetup() {
        assertEquals(List.of(), read(",\"examples\":5").examples());
        assertEquals(List.of("a"), read(",\"examples\":[\"a\",\"" + "x".repeat(300) + "\"]").examples());
    }

    private static ServerConfig read(String more) {
        return new ConfigReader().read(JsonParser.parseString(SETUP.formatted(more)).getAsJsonObject());
    }

    private static List<String> draw(ServerConfig config) {
        ChatArea area = new ChatArea(320, 200, 12, 9, 8, 1, 0.5f, true);
        Recorder recorder = new Recorder();
        new SetupPreview(new FixedWidth(), name -> null, (key, arguments) -> key)
                .of(config, "play.example.org", true)
                .draw(recorder, new ChatFrame(426, 240, -1, -1, 1, area));
        return recorder.texts();
    }

}
