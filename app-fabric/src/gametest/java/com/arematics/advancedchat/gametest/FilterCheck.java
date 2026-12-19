package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.IntStream;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.filter.FilterAction;
import com.arematics.advancedchat.core.filter.FilterCondition;
import com.arematics.advancedchat.core.filter.FilterFile;
import com.arematics.advancedchat.core.filter.FilterMatch;
import com.arematics.advancedchat.core.filter.FilterSource;
import com.arematics.advancedchat.core.filter.Notice;
import com.arematics.advancedchat.core.filter.Replacement;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

/** Builds filters with the real mouse and sends messages through them. */
class FilterCheck {

    private static final int LOAD_FILTERS = 50;
    private static final int LOAD_MESSAGES = 2000;

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;

    FilterCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run() {
        context.runOnClient(mc -> {
            vanilla(mc).clearMessages(false);
            vanilla(mc).addServerSystemMessage(Component.literal("Please vote for us"));
            chat.openSettings();
        });
        pointer.waitFor("link:filters");
        context.takeScreenshot("settings-pages");
        pointer.click("link:filters");
        pointer.waitFor("new");
        context.takeScreenshot("filters-empty");

        checkCreating();
        checkTab();
        checkSubFilter();
        checkList();
        closeScreens();
        checkMessage();
        checkTabContent();
        checkHiding();
        checkSymbols();
        checkLoad();
        context.runOnClient(mc -> {
            chat.filters().set(List.of());
            vanilla(mc).clearMessages(false);
        });
    }

    private void checkCreating() {
        pointer.click("new");
        pointer.waitFor("text");
        pointer.click("text");
        context.getInput().typeChars("vote");
        context.waitTick();
        context.takeScreenshot("filter-editor");

        pointer.scrollTo("replacement");
        pointer.choose("replacement", Replacement.FOUND_TEXT.ordinal());
        pointer.waitFor("new_text");
        pointer.scrollTo("new_text");
        pointer.click("new_text");
        context.getInput().typeChars("&aVOTE&r now");
        pointer.scrollTo("highlighted");
        pointer.click("highlighted");
        pointer.waitFor("background");
        context.takeScreenshot("filter-editor-colors");
        pointer.scrollTo("notice");
        pointer.choose("notice", Notice.TOAST.ordinal());
        pointer.scrollTo("sound");
        Noises.forget();
        pointer.choose("sound", 1);
        Checks.check("chosen sound is played", Noises.contains("sound block.note_block.bell"));
        pointer.scrollTo("narrate");
        pointer.click("narrate");
        context.waitTick();
        context.takeScreenshot("filter-editor-end");
        Checks.equal("trying out shows nothing outside", List.of(), filters().stream()
                .filter(filter -> chat.filters().hits(filter.id()) > 0).toList());
    }

    private void checkTab() {
        pointer.scrollTo("tab");
        pointer.click("tab");
        pointer.waitForNo("tab");
        context.takeScreenshot("filter-tab-created");
        String id = filters().getFirst().id();
        Layout layout = context.computeOnClient(mc -> chat.layout().layout());
        Checks.equal("filter has an own tab", List.of(id), layout.tabs().getLast().filters());
    }

    /** Expects one message the filter finds and others it does not. */
    private void checkTabContent() {
        OpenChat open = new OpenChat(context);
        Layout before = context.computeOnClient(mc -> chat.layout().layout());
        send(Component.literal("Something else"));
        context.runOnClient(mc -> chat.layout().detach(before.tabs().getLast().id()));
        open.open();
        context.takeScreenshot("filter-tab");
        open.close();

        String tab = before.tabs().getLast().id();
        context.runOnClient(mc -> TabEditor.open(
                chat.screens(), chat.layout(), chat.history(), chat.filters(), chat::openFilters, I18n::get,
                chat.measurer(), tab
        ));
        pointer.waitFor("manage_filters");
        context.takeScreenshot("tab-filters");
        String toggle = "filter:" + filters().getFirst().id();
        pointer.scrollTo(toggle);
        pointer.click(toggle);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.equal("filter can be removed from the tab", List.of(), context.computeOnClient(mc ->
                chat.layout().layout().tab(tab).filters()));
        context.runOnClient(mc -> chat.layout().setLayout(before.remove(tab)));
    }

    private void checkSubFilter() {
        pointer.scrollTo("children");
        pointer.click("children");
        pointer.waitFor("paste");
        pointer.click("new");
        pointer.waitFor("text");
        pointer.click("text");
        context.getInput().typeChars("now");
        pointer.scrollTo("replacement");
        pointer.choose("replacement", Replacement.BACKWARDS.ordinal());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("paste");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("narrate");
        pointer.scrollTo("name");
        pointer.click("name");
        context.getInput().typeChars("!");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("paste");

        ChatFilter filter = filters().getFirst();
        Checks.equal("filter is created in the editor", new FilterAction(
                Replacement.FOUND_TEXT, "&aVOTE&r now", null, false, filter.action().background(),
                Notice.TOAST, "block.note_block.bell", true
        ), filter.action());
        Checks.equal("sub-filter is created", "now", filter.children().getFirst().condition().text());
        Checks.check("screen still works after a sub-screen", filter.name().contains("!"));
        Checks.equal("filters are stored", filters(), stored());
    }

    private void checkList() {
        String id = filters().getFirst().id();
        pointer.click("edit:" + id);
        pointer.waitFor("share");
        pointer.scrollTo("share");
        pointer.click("share");
        context.waitTick();
        context.takeScreenshot("filter-shared");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("paste");
        pointer.click("paste");
        pointer.waitFor("text");
        pointer.scrollTo("delete");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("paste");
        Checks.equal("shared filter is pasted", filters().getFirst().action(), filters().getLast().action());

        String pasted = filters().getLast().id();
        pointer.click("up:" + pasted);
        pointer.waitFor("down:" + pasted);
        Checks.equal("filter is moved up", pasted, filters().getFirst().id());
        pointer.click("enabled:" + pasted);
        context.waitTick();
        Checks.check("filter is turned off", !filters().getFirst().enabled());

        pointer.click("test");
        context.getInput().pressKey(InputConstants.KEY_END);
        context.getInput().typeChars(", vote!");
        context.waitTick();
        context.takeScreenshot("filters-list");

        pointer.click("edit:" + pasted);
        pointer.waitFor("delete");
        pointer.scrollTo("delete");
        pointer.click("delete");
        pointer.waitForNo("edit:" + pasted);
        Checks.equal("filter is deleted", List.of(id), filters().stream().map(ChatFilter::id).toList());
    }

    private void checkMessage() {
        Noises.forget();
        send(Component.literal("Please ").append(Component.literal("vote")
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/list")))));
        ChatMessage message = chat.history().messages().getLast();
        Checks.equal("message is changed", "Please VOTE won", message.display().plain());
        Checks.equal("original stays", "Please vote", message.original().plain());
        Checks.check("highlight", message.background() != null);
        Checks.check("sound", Noises.contains("sound block.note_block.bell"));
        Checks.check("read aloud", Noises.contains("voice Please VOTE won"));

        context.waitTicks(15);
        context.takeScreenshot("filter-message");
        int before = chat.history().messages().size();
        context.runOnClient(mc -> chat.actions().performClick(message.display().spans().getLast().style().handle()));
        context.waitFor(mc -> chat.history().messages().size() > before);
        Checks.passed("new text can still be clicked");
    }

    private void checkHiding() {
        context.runOnClient(mc -> chat.filters().set(List.of(filter("hide", "secret", new FilterAction(
                Replacement.HIDE, "", null, false, null, Notice.ACTION_BAR, "", false
        )))));
        int before = chat.history().messages().size();
        send(Component.literal("A secret message"));
        Checks.equal("message is hidden", before, chat.history().messages().size());
        context.waitTick();
        context.takeScreenshot("filter-action-bar");
    }

    /** Servers mark friends or ranks with symbols of their resource pack. */
    private void checkSymbols() {
        ChatFilter filter = ChatFilter.create("Diamond", ":item/diamond:");
        context.runOnClient(mc -> {
            chat.filters().set(List.of(filter));
            vanilla(mc).clearMessages(false);
            for (String symbol : List.of("item/emerald", "item/diamond")) {
                Component sprite = Component.object(new AtlasSprite(
                        Identifier.withDefaultNamespace("items"), Identifier.withDefaultNamespace(symbol)
                ));
                vanilla(mc).addServerSystemMessage(Component.empty().append(sprite).append(" Alex: " + symbol));
            }
        });
        long hits = context.computeOnClient(mc -> chat.filters().hits(filter.id()));
        Checks.equal("a filter tells symbols apart", 1L, hits);
        context.waitTick();
        context.takeScreenshot("filter-symbols");
        checkSymbolsInEditor();
    }

    /** The text box shows the symbols while the filter keeps their names. */
    private void checkSymbolsInEditor() {
        context.runOnClient(mc -> chat.openFilters());
        pointer.waitFor("new");
        context.takeScreenshot("filter-symbols-list");
        pointer.click("new");
        pointer.waitFor("text");
        pointer.click("text");
        context.getInput().typeChars("Hi :item/emerald::item/stone_sword: :item/nothing: ab");
        context.waitTick();
        context.takeScreenshot("filter-symbols-editor");
        String copied = context.computeOnClient(mc -> {
            EditBox box = (EditBox) pointer.find("text");
            box.setHighlightPos(0);
            return box.getHighlighted();
        });
        Checks.equal("copies names", "Hi :item/emerald::item/stone_sword: :item/nothing: ab", copied);
        context.waitTick();
        context.takeScreenshot("filter-symbols-selected");
        context.getInput().pressKey(InputConstants.KEY_END);
        for (int count = 0; count < 19; count++) context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        context.waitTick();
        context.takeScreenshot("filter-symbols-deleted");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("new");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.equal("names are stored and one press deletes a symbol", "Hi :item/emerald:",
                     filters().getLast().condition().text());
    }

    private void checkLoad() {
        List<ChatFilter> many = IntStream.range(0, LOAD_FILTERS).mapToObj(index -> filter(
                "load-" + index, "ordinary|number " + index,
                new FilterAction(Replacement.KEEP, "", index, false, null, Notice.NONE, "", false)
        )).toList();
        double milliseconds = context.computeOnClient(mc -> {
            chat.filters().set(many);
            long start = System.nanoTime();
            for (int index = 0; index < LOAD_MESSAGES; index++) {
                vanilla(mc).addServerSystemMessage(Component.literal("Some ordinary message number " + index));
            }
            return (System.nanoTime() - start) / 1e6 / LOAD_MESSAGES;
        });
        Checks.check(String.format("%d filters: %.3f ms per message", LOAD_FILTERS, milliseconds), milliseconds < 1);
    }

    private ChatFilter filter(String id, String pattern, FilterAction action) {
        FilterCondition condition = new FilterCondition(
                FilterMatch.REGEX, pattern, false, FilterSource.ANYONE, "", ""
        );
        return new ChatFilter(id, id, true, condition, action, List.of());
    }

    private void send(Component message) {
        context.runOnClient(mc -> vanilla(mc).addServerSystemMessage(message));
    }

    private void closeScreens() {
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("link:filters");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.passed("escape leads back step by step");
    }

    private List<ChatFilter> filters() {
        return context.computeOnClient(mc -> chat.filters().list());
    }

    private List<ChatFilter> stored() {
        try {
            return new FilterFile(
                    FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next/filters.json")
            ).read();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private ChatComponent vanilla(Minecraft minecraft) {
        return minecraft.gui.hud.getChat();
    }

}
