package com.arematics.advancedchat.core.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.Placement;
import com.arematics.advancedchat.core.layout.TabMatch;
import com.arematics.advancedchat.core.layout.WindowState;
import com.arematics.advancedchat.core.server.ConfigReader;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class SharedProfileTest {

    private static final String START = "{\"type\":\"advancedchat-profile\"";

    @Test
    void everythingArrives() {
        ChatFilter filter = ChatFilter.create("Trade", "selling");
        ChatTab all = ChatTab.create("All").withPinned(true).withScale(120);
        ChatTab trade = ChatTab.create("Trade").withMatch(TabMatch.FILTER).withFilters(List.of(filter.id()))
                .withStartInput("$").withExclusive(true);
        Layout layout = new Layout(List.of(all, trade), List.of(
                new WindowState(List.of(all.id()), all.id(), null, true),
                new WindowState(List.of(trade.id()), trade.id(), Placement.ofShares(1, 1, .4, .3), false)
        ));
        Profile profile = Profile.create("Mine")
                .withSettings(Map.of("time.enabled", "true")).withLayout(layout).withFilters(List.of(filter));

        Profile read = SharedProfile.read("\uFEFF" + SharedProfile.write(profile, "Mine") + "\n", "Unnamed");
        assertEquals("Mine", read.name());
        assertEquals(profile.settings(), read.settings());
        assertEquals(layout, read.layout());
        assertEquals(List.of(filter), read.filters());
        assertNotEquals(profile.id(), read.id());
    }

    @Test
    void theProfileOfAServerContainsWhatTheServerSets() {
        ServerSource server = new ServerSource("play.example.org", new ConfigReader().read(JsonParser.parseString("""
                {"id":"players","revision":"1","name":"Players","settings":{"time.enabled":true},
                "tabs":[{"id":"trade","name":"Trade","match":"filter","filters":["Sell"]}],
                "filters":[{"name":"Sell","condition":{"text":"selling"}}]}
                """).getAsJsonObject()), true, "1", false);
        Profile read = SharedProfile.read(SharedProfile.write(Profile.create(server), "Players"), "Unnamed");

        assertEquals(null, read.server());
        assertEquals(Map.of("time.enabled", "true"), read.settings());
        assertEquals("Trade", read.layout().tabs().getLast().name());
        assertEquals(List.of(read.filters().getFirst().id()), read.layout().tabs().getLast().filters());
    }

    @Test
    void unknownPartsAreLeftOut() {
        Profile read = SharedProfile.read(START + """
                ,"settings":{"time.enabled":"maybe","new.setting":"1","time.format":"HH:mm"},
                "tabs":[{"id":"a","name":"A","match":"ALL","text":"","startInput":""},
                {"id":"b","name":"B","match":"FUTURE","text":"","startInput":""},{"id":"c"},7],
                "windows":[{"tabs":["a"]},{"active":"a"},{"tabs":["a","b"],"active":"b"}],
                "filters":[{"id":"1","condition":{"match":"CONTAINS","text":"x"}},
                {"id":"1","condition":{"match":"CONTAINS","text":"y"}},
                {"id":"2","condition":{"match":"FUTURE"},"action":{"replacement":"HIDE"}},
                {"id":"3","condition":{"text":"z"},"children":[{"id":"4","condition":{"match":"FUTURE"}}]}]}
                """, "Unnamed");

        assertEquals("Unnamed", read.name());
        assertEquals(Map.of("time.format", "HH:mm"), read.settings());
        assertEquals(List.of("A"), read.layout().tabs().stream().map(ChatTab::name).toList());
        assertEquals("a", read.layout().windows().getFirst().active());
        assertEquals(List.of("x", "y"), read.filters().stream().map(filter -> filter.condition().text()).toList());
        assertEquals(2, read.filters().stream().map(ChatFilter::id).distinct().count());
    }

    @Test
    void anEmptyProfileWorks() {
        Profile read = SharedProfile.read(START + ",\"name\":\" §c\\n\"}", "Unnamed");
        assertEquals("Unnamed", read.name());
        assertEquals(1, read.layout().tabs().size());
        assertEquals("x".repeat(Profile.MAX_NAME),
                     SharedProfile.read(START + ",\"name\":\"" + "x".repeat(99) + "\"}", "").name());
    }

    @Test
    void everythingElseIsRefused() {
        String tooManyTabs = START + ",\"tabs\":[" + "{},".repeat(100) + "{}]}";
        String tooDeep = START + ",\"filters\":" + "[".repeat(20_000) + "]".repeat(20_000) + "}";
        String tooLong = START + ",\"name\":\"" + "x".repeat(SharedProfile.MAX_LENGTH) + "\"}";
        for (String text : List.of(
                "", "hello", "[]", "{}", "null", "{\"type\":\"other\"}", START, START + ",\"tabs\":1}",
                tooManyTabs, tooDeep, tooLong
        )) {
            assertThrows(IllegalArgumentException.class, () -> SharedProfile.read(text, "Unnamed"));
        }
        assertTrue(SharedProfile.write(Profile.create("x"), "x").startsWith(START));
    }

}
