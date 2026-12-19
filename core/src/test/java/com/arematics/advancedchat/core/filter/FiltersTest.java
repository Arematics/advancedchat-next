package com.arematics.advancedchat.core.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.platform.NativeHandle;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextSpan;
import com.arematics.advancedchat.api.text.TextStyle;
import org.junit.jupiter.api.Test;

class FiltersTest {

    private static final NativeHandle LINK = new NativeHandle() {

    };
    private static final TextStyle CLICKABLE =
            new TextStyle(0x55FFFF, true, false, false, false, false, LINK);

    private final List<String> notices = new ArrayList<>();
    private Instant now = Instant.EPOCH;
    private String server = "play.example.com";

    @Test
    void untouchedMessageStaysTheSameObject() {
        ChatMessage message = message("hello");

        assertSame(message, filters(replace("bye", "x")).process(message));
    }

    @Test
    void replacesEveryFindIgnoringCase() {
        assertEquals("cat and cat", shown("Dog and dog", replace("dog", "cat")));
        assertEquals("Dog and cat", shown("Dog and dog", filter(
                new FilterCondition(FilterMatch.CONTAINS, "dog", true, FilterSource.ANYONE, "", ""), text("cat")
        )));
    }

    @Test
    void searchedTextIsNoPattern() {
        assertEquals("x", shown("[a.b]", replace("[a.b]", "x")));
    }

    @Test
    void originalIsKeptForTabsAndStacking() {
        ChatMessage result = filters(replace("dog", "cat")).process(message("dog"));

        assertEquals("dog", result.original().plain());
    }

    @Test
    void groupsAndMistakesInTheNewText() {
        assertEquals("Alex says hi", shown("<Alex> hi", regex("<(?<name>\\w+)> (.*)", "${name} says $2")));
        assertEquals("$7 ${no} $ 5$", shown("a", regex("a", "$7 ${no} $ 5$")));
        assertEquals("[]", shown("a", regex("a(b)?", "[$1]")));
    }

    @Test
    void newTextKeepsClicksAndUsesColorCodes() {
        ChatText text = ChatText.of("Go to ").append(ChatText.of("spawn", CLICKABLE));
        ChatText result = filters(replace("spawn", "the &cred &lplace&r && &#12ab34$0&x"))
                .process(message(text)).display();

        assertEquals("Go to the red place & spawn&x", result.plain());
        assertEquals(CLICKABLE, styleOf(result, "the "));
        assertEquals(new TextStyle(0xFF5555, false, false, false, false, false, LINK), styleOf(result, "red "));
        assertEquals(new TextStyle(0xFF5555, true, false, false, false, false, LINK), styleOf(result, "place"));
        assertEquals(CLICKABLE, styleOf(result, " & "));
        assertEquals(new TextStyle(0x12AB34, false, false, false, false, false, LINK), styleOf(result, "spawn"));
    }

    @Test
    void codesInsideTheMessageAreNotUsed() {
        assertEquals("!&cred $1", shown("&cred $1", regex(".+", "!$0")));
    }

    @Test
    void wholeMessageIsReplacedOnce() {
        FilterAction action = action(Replacement.WHOLE_MESSAGE, "found $0");

        assertEquals("found a", shown("a b a", filter(contains("a"), action)));
    }

    @Test
    void effects() {
        assertEquals("olleh 😀!", shown("hello 😀!", filter(contains("hello"), action(Replacement.BACKWARDS, ""))));
        assertEquals("!😀", shown("😀!", filter(contains("😀!"), action(Replacement.BACKWARDS, ""))));
        assertEquals("Level XIV of 12345, MMXXVI, 0", shown(
                "Level 14 of 12345, 2026, 0", filter(any(), action(Replacement.ROMAN, ""))
        ));
        assertEquals("Hewwo", shown("Hello", filter(any(), action(Replacement.OWO, ""))));
        assertEquals("a😀b", shown("a😀b", filter(any(), action(Replacement.RAINBOW, ""))));
    }

    @Test
    void colorsOnlyTheFindOrEverything() {
        ChatText part = filters(filter(contains("b"), color(0xFF0000, false))).process(message("abc")).display();
        assertNull(styleOf(part, "a").color());
        assertEquals(0xFF0000, styleOf(part, "b").color());

        ChatText whole = filters(filter(contains("b"), color(0xFF0000, true))).process(message("abc")).display();
        whole.spans().forEach(span -> assertEquals(0xFF0000, span.style().color()));
    }

    @Test
    void hidesAndStillTellsThePlayer() {
        FilterAction action = new FilterAction(
                Replacement.HIDE, "", null, false, null, Notice.ACTION_BAR, "block.note_block.bell", true
        );

        assertNull(filters(filter(contains("vote"), action)).process(message("Please vote")));
        assertEquals(List.of("bar Please vote", "narrate Please vote", "sound block.note_block.bell"), notices);
    }

    @Test
    void manyMessagesPlayOneSound() {
        Filters filters = filters(filter(any(), new FilterAction(
                Replacement.KEEP, "", null, false, 0x112233, Notice.NONE, "bell", false
        )));

        assertEquals(0x99112233, filters.process(message("a")).background());
        filters.process(message("b"));
        now = now.plusMillis(100);
        filters.process(message("c"));

        assertEquals(List.of("sound bell", "sound bell"), notices);
        assertEquals(3, filters.hits(filters.list().getFirst().id()));
    }

    @Test
    void laterFiltersSeeTheResultOfEarlierOnes() {
        assertEquals("c", shown("a", replace("a", "b"), replace("b", "c")));
        assertEquals("b", shown("a", replace("b", "c"), replace("a", "b")));
        assertEquals("a", shown("a", replace("a", "b").withEnabled(false)));
    }

    @Test
    void subFiltersOnlyWorkOnTheFind() {
        ChatFilter parent = regex("\\[.*?]", "$0");
        ChatFilter nested = new ChatFilter(
                parent.id(), "", true, parent.condition(), parent.action(), List.of(replace("a", "x"))
        );

        assertEquals("a [x] a [bx]", shown("a [a] a [ba]", nested));
    }

    @Test
    void conditions() {
        ChatMessage fromAlex = ChatMessage.received(
                ChatText.of("a"), MessageSource.PLAYER, now, new Sender(UUID.randomUUID(), "Alex"), null, null
        );
        assertEquals("b", shown(fromAlex, when(FilterSource.PLAYERS, " alex", "Example.com")));
        assertEquals("a", shown(fromAlex, when(FilterSource.SERVER, "", "")));
        assertEquals("a", shown(fromAlex, when(FilterSource.ANYONE, "Steve", "")));
        assertEquals("a", shown(message("a"), when(FilterSource.ANYONE, "Alex", "")));
        ChatMessage recognized = message("a").withSender(new Sender(null, "Alex"));
        assertEquals("b", shown(recognized, when(FilterSource.PLAYERS, "", "")));
        assertEquals("a", shown(recognized, when(FilterSource.SERVER, "", "")));
        server = "";
        assertEquals("a", shown(fromAlex, when(FilterSource.ANYONE, "", "example.com")));
    }

    @Test
    void symbolsHaveNames() {
        ChatText text = symbol("item/gui/friend").append(ChatText.of(" Alex » hi"));
        ChatMessage friend = message(text);
        ChatMessage newbie = message(symbol("item/gui/newbie").append(ChatText.of(" Ben » hi")));

        ChatFilter filter = replace(":item/gui/friend:", "[F]");
        assertEquals("[F] Alex » hi", shown(friend, filter));
        assertSame(newbie, filters(filter).process(newbie));
        assertEquals("\uFFFC <Alex> » hi", shown(friend, regex("(?<=friend: )(\\w+)", "<$1>")));

        // A find that only covers a part of the name takes the whole symbol
        assertEquals("F Alex » hi", shown(friend, replace("gui/friend", "F")));
        ChatText kept = filters(regex("^(:.*:) (\\w+) »", "$2 $1")).process(friend).display();
        assertEquals("Alex \uFFFC hi", kept.plain());
        assertEquals(new Symbol("item/gui/friend"), styleOf(kept, "\uFFFC").handle());
    }

    /** Filters of a server or a stranger must not fill the memory. */
    @Test
    void textsCannotGrowWithoutLimit() {
        ChatFilter grow = replace("a", "a".repeat(1000));
        assertEquals(1000, shown("a", grow, grow, grow, grow).length());

        ChatFilter repeat = regex("(?s).+", "$0".repeat(500));
        assertTrue(shown("a".repeat(100), repeat, repeat, repeat, repeat).length() <= 32_768);

        ChatFilter whole = filter(any(), action(Replacement.WHOLE_MESSAGE, "$0".repeat(500)));
        assertTrue(shown("a".repeat(100), whole, whole, whole, whole).length() <= 32_768);

        String longText = "a".repeat(50_000);
        assertEquals("b".repeat(50_000), shown(longText, replace("a", "b")));
    }

    @Test
    void unfinishedAndBrokenFiltersDoNothing() {
        ChatFilter broken = regex("([", "x");
        Filters filters = filters(replace("", "x"), broken);

        assertEquals("a", filters.process(message("a")).display().plain());
        assertEquals(FilterProblem.INVALID, filters.problem(broken.id()));
    }

    private ChatText symbol(String name) {
        return ChatText.of("\uFFFC", new TextStyle(null, false, false, false, false, false, new Symbol(name)));
    }

    private String shown(String text, ChatFilter... filters) {
        return shown(message(text), filters);
    }

    private String shown(ChatMessage message, ChatFilter... filters) {
        return filters(filters).process(message).display().plain();
    }

    private Filters filters(ChatFilter... filters) {
        return new Filters(Arrays.asList(filters), () -> server, new RecordingNotifier(), () -> now);
    }

    private ChatMessage message(String text) {
        return message(ChatText.of(text));
    }

    private ChatMessage message(ChatText text) {
        return ChatMessage.received(text, MessageSource.SERVER, now, null, null, null);
    }

    private TextStyle styleOf(ChatText text, String content) {
        return text.spans().stream()
                .filter(span -> span.content().equals(content))
                .map(TextSpan::style)
                .findFirst().orElseThrow();
    }

    private ChatFilter replace(String searched, String newText) {
        return filter(contains(searched), text(newText));
    }

    private ChatFilter regex(String pattern, String newText) {
        return filter(new FilterCondition(FilterMatch.REGEX, pattern, false, FilterSource.ANYONE, "", ""), text(newText));
    }

    private ChatFilter when(FilterSource source, String sender, String address) {
        return filter(new FilterCondition(FilterMatch.CONTAINS, "a", false, source, sender, address), text("b"));
    }

    private ChatFilter filter(FilterCondition condition, FilterAction action) {
        return new ChatFilter(UUID.randomUUID().toString(), "name", true, condition, action, List.of());
    }

    private FilterCondition contains(String text) {
        return new FilterCondition(FilterMatch.CONTAINS, text, false, FilterSource.ANYONE, "", "");
    }

    private FilterCondition any() {
        return new FilterCondition(FilterMatch.ANY, "", false, FilterSource.ANYONE, "", "");
    }

    private FilterAction text(String text) {
        return action(Replacement.FOUND_TEXT, text);
    }

    private FilterAction action(Replacement replacement, String text) {
        return new FilterAction(replacement, text, null, false, null, Notice.NONE, "", false);
    }

    private FilterAction color(int color, boolean message) {
        return new FilterAction(Replacement.KEEP, "", color, message, null, Notice.NONE, "", false);
    }

    private record Symbol(String symbol) implements NativeHandle {

    }

    private class RecordingNotifier implements Notifier {

        @Override
        public void playSound(String sound) {
            notices.add("sound " + sound);
        }

        @Override
        public void showToast(ChatText title, ChatText text) {
            notices.add("toast " + text.plain());
        }

        @Override
        public void showActionBar(ChatText text) {
            notices.add("bar " + text.plain());
        }

        @Override
        public void narrate(String text) {
            notices.add("narrate " + text);
        }

    }

}
