package com.arematics.advancedchat.core.filter;

import java.util.List;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.core.SearchText;
import com.arematics.advancedchat.core.ui.Form;
import com.arematics.advancedchat.core.ui.MessagePreview;
import org.jetbrains.annotations.NotNull;

/** An input for a message and below it what the filters make of it. Never plays sounds or shows notices. */
class FilterTest {

    static final String INPUT = "test";

    private static final int MAX_TEXT = 256;
    private static final int LINES = 2;

    private final FilterScreens context;
    private final ChatMessage sample;
    private final String sampleText;
    private final MessagePreview preview;
    private final Form form;
    private ChatMessage message;

    /** @param sample shown until the player types something else */
    FilterTest(@NotNull FilterScreens context, @NotNull ChatMessage sample) {
        this.context = context;
        this.form = context.form();
        this.preview = new MessagePreview(context.measurer(), LINES);
        this.sample = sample;
        this.message = sample;

        String text = SearchText.of(sample.original()).text().replace('\n', ' ');
        this.sampleText = text.substring(0, Math.min(MAX_TEXT, text.length()));
    }

    /** @param text typed by the player; the colors of the sample stay until it is changed */
    void type(@NotNull String text) {
        message = text.equals(sampleText) ? sample : context.message(text);
    }

    void run(@NotNull List<ChatFilter> filters) {
        // Who wrote the message and where cannot be typed, so it does not matter here
        FilterRun run = new FilterRun(filters.stream().map(ChatFilter::anywhere).toList());
        ChatMessage received = message.withDisplay(message.original()).withBackground(null);
        FilterResult result = run.apply(received, "");
        preview.show(List.of(result.isHidden()
                ? received.withDisplay(ChatText.of(form.text("test.hidden"), Form.DESCRIPTION))
                : Filters.show(received, result)));
    }

    @NotNull UiNode node() {
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Group(Direction.ROW, false, List.of(
                        new UiNode.Sized(40, new UiNode.Label(ChatText.of(form.text(INPUT), Form.DESCRIPTION))),
                        new UiNode.TextInput(INPUT, sampleText, MAX_TEXT, form.text("test.hint"), true)
                )),
                preview.node()
        ));
    }

}
