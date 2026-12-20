package com.arematics.advancedchat.app;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.core.profile.Profile;
import com.arematics.advancedchat.core.profile.ProfilePage;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Keys for what is needed while playing. Only the arrow keys are assigned at first, the game itself does not need them.
 * They do nothing while a screen is open, otherwise they would react to typing.
 */
class Hotkeys {

    private static final int NO_KEY = InputConstants.UNKNOWN.getValue();

    private final KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("advancedchat-next", "main")
    );
    private final Map<KeyMapping, Consumer<AdvancedChat>> actions = new LinkedHashMap<>();
    private final Supplier<@Nullable AdvancedChat> chat;
    private final Runnable openSettings;

    /**
     * @param chat         gives null as long as it has not started
     * @param openSettings also works if it never starts
     */
    Hotkeys(@NotNull Supplier<@Nullable AdvancedChat> chat, @NotNull Runnable openSettings) {
        this.chat = chat;
        this.openSettings = openSettings;
    }

    void register() {
        KeyMapping settings = key("settings", NO_KEY);
        actions.put(key("last_message", InputConstants.KEY_UP), chat -> chat.opener().openWithLastMessage());
        actions.put(key("chat_moving", NO_KEY), chat -> chat.opener().openMoving());
        actions.put(key("always_visible", NO_KEY), this::toggleAlwaysVisible);
        actions.put(key("next_tab", InputConstants.KEY_RIGHT), chat -> showNeighbor(chat, 1));
        actions.put(key("previous_tab", InputConstants.KEY_LEFT), chat -> showNeighbor(chat, -1));
        actions.put(key("unread_tab", InputConstants.KEY_DOWN), this::showNextUnread);
        actions.put(key("next_profile", NO_KEY), this::useNextFavorite);

        ClientTickEvents.START_CLIENT_TICK.register(minecraft -> {
            AdvancedChat started = chat.get();
            if (started != null) started.opener().tick();
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (settings.consumeClick()) openSettings.run();
            actions.forEach((key, action) -> {
                while (key.consumeClick()) run(action);
            });
        });
    }

    private KeyMapping key(String name, int assigned) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.advancedchat-next." + name, assigned, category
        ));
    }

    private void run(Consumer<AdvancedChat> action) {
        AdvancedChat started = chat.get();
        if (started != null && started.isPlaying()) action.accept(started);
    }

    private void toggleAlwaysVisible(AdvancedChat chat) {
        announce(chat, chat.toggleAlwaysVisible() ? "always_visible.on" : "always_visible.off");
    }

    private void showNeighbor(AdvancedChat chat, int step) {
        announceTab(chat, chat.layout().showNeighbor(step), "no_other_tab");
    }

    private void showNextUnread(AdvancedChat chat) {
        announceTab(chat, chat.layout().showNextUnread(), "no_unread_tab");
    }

    private void announceTab(AdvancedChat chat, @Nullable String tab, String otherwise) {
        if (tab == null) {
            announce(chat, otherwise);
        } else {
            announce(chat, "tab", tab);
        }
    }

    private void useNextFavorite(AdvancedChat chat) {
        Profile profile = chat.profiles().selectNextFavorite();
        if (profile == null) {
            announce(chat, "no_favorites");
        } else {
            announce(chat, "profile", ProfilePage.nameOf(profile, I18n::get));
        }
    }

    private void announce(AdvancedChat chat, String text, Object... arguments) {
        chat.notifier().showActionBar(ChatText.of(I18n.get("advancedchat.hotkey." + text, arguments)));
    }

}
