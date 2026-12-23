package com.arematics.advancedchat.core.profile;

import java.time.InstantSource;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.platform.Notifier;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.platform.TextMeasurer;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.ChatStyle;
import com.arematics.advancedchat.core.MessageHistory;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.filter.Filters;
import com.arematics.advancedchat.core.layout.ChatLayout;
import com.arematics.advancedchat.core.layout.ChatTab;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.layout.LayoutActions;
import com.arematics.advancedchat.core.layout.SampleMessages;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.arematics.advancedchat.core.menu.MenuEntry;
import com.arematics.advancedchat.core.server.ServerConfig;
import org.jetbrains.annotations.NotNull;

/** Makes a chat as it would be with the setup of a server, with messages nobody has written. */
public class SetupPreview {

    private final TextMeasurer measurer;
    private final Symbols symbols;
    private final Translator translator;

    public SetupPreview(@NotNull TextMeasurer measurer, @NotNull Symbols symbols, @NotNull Translator translator) {
        this.measurer = measurer;
        this.symbols = symbols;
        this.translator = translator;
    }

    /**
     * @param address of the server, some filters only work there
     * @param themed  whether the player wants the look of servers
     */
    @NotNull ChatLayout of(@NotNull ServerConfig config, @NotNull String address, boolean themed) {
        Settings settings = new Settings();
        settings.load(Layer.SERVER, config.settings());
        Profile profile = Profile.create(new ServerSource(address, config, false, config.revision(), false));

        Filters filters = new Filters(config.filters(), () -> address, new Silence(), InstantSource.system());
        SampleMessages samples = new SampleMessages(translator, symbols);
        List<ChatMessage> written = config.examples().isEmpty()
                ? samples.of(config.tabs(), config.filters())
                : samples.of(config.examples());
        List<ChatMessage> messages = written.stream().map(filters::process).filter(Objects::nonNull).toList();
        MessageHistory history = new MessageHistory(Math.max(1, messages.size()), 0);
        history.restore(messages);
        ChatLayout chat = new ChatLayout(
                history, measurer, InstantSource.system(), ChatStyle.of(settings), profile.layout(),
                new Untouchable(filters, translator)
        );
        if (themed && settings.get(ChatSettings.SERVER_THEME)) chat.setTheme(profile.look());
        return chat;
    }

    /** Nothing in an example can be clicked. */
    private record Untouchable(Filters filters, Translator translator) implements LayoutActions {

        @Override
        public void save(@NotNull Layout layout) {
        }

        @Override
        public void edit(@NotNull String tab) {
        }

        @Override
        public void openSettings() {
        }

        @Override
        public boolean finds(@NotNull String filter, @NotNull ChatMessage message) {
            return filters.finds(filter, message);
        }

        @Override
        public @NotNull ChatTab createTab() {
            return ChatTab.create("");
        }

        @Override
        public @NotNull String text(@NotNull String key) {
            return translator.translate(key);
        }

        @Override
        public @NotNull String nameOf(@NotNull ChatTab tab) {
            return TabEditor.nameOf(tab, translator);
        }

        @Override
        public @NotNull List<MenuEntry> menuOf(@NotNull ChatMessage message, @NotNull Consumer<String> writeCommand) {
            return List.of();
        }

    }

    /** Filters may play sounds, but not for messages nobody has written. */
    private static class Silence implements Notifier {

        @Override
        public void playSound(@NotNull String sound) {
        }

        @Override
        public void showToast(@NotNull ChatText title, @NotNull ChatText text) {
        }

        @Override
        public void showActionBar(@NotNull ChatText text) {
        }

        @Override
        public void narrate(@NotNull String text) {
        }

    }

}
