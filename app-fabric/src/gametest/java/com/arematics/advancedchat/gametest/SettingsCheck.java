package com.arematics.advancedchat.gametest;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import com.arematics.advancedchat.api.config.Setting;
import com.arematics.advancedchat.api.message.ChatMessage;
import com.arematics.advancedchat.api.message.MessageSource;
import com.arematics.advancedchat.api.message.Sender;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.app.AdvancedChat;
import com.arematics.advancedchat.core.ChatSettings;
import com.arematics.advancedchat.core.config.Layer;
import com.arematics.advancedchat.core.config.Settings;
import com.arematics.advancedchat.core.config.SettingsFile;
import com.arematics.advancedchat.core.layout.TabEditor;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import io.wispforest.owo.ui.core.ParentUIComponent;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/** Changes settings like a player and checks that they are applied and stored. */
class SettingsCheck {

    private final ClientGameTestContext context;
    private final AdvancedChat chat;
    private final OwoPointer pointer;

    SettingsCheck(ClientGameTestContext context, AdvancedChat chat) {
        this.context = context;
        this.chat = chat;
        this.pointer = new OwoPointer(context);
    }

    void run() {
        checkTranslations();
        openFromChatOptions();
        checkControls();
        checkUndoAndReset();
        checkSearch();
        checkClosing();
        checkOwnName();
        checkKeepingMessages();
        resetAll();
        checkGerman();
    }

    private void openFromChatOptions() {
        context.setScreen(() -> new ChatOptionsScreen(null, Minecraft.getInstance().options));
        context.waitTick();
        context.takeScreenshot("settings-button");
        int[] position = context.computeOnClient(mc -> {
            AbstractWidget button = Screens.getWidgets(mc.gui.screen()).stream()
                    .filter(widget -> widget.getMessage().getString().equals("AdvancedChat"))
                    .findFirst().orElseThrow();
            int scale = (int) mc.getWindow().getGuiScale();
            return new int[] {(button.getX() + 10) * scale, (button.getY() + 10) * scale};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTick();
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        pointer.waitFor("look.visible_seconds");
        context.takeScreenshot("settings-look");
        Checks.passed("settings open from the chat options");
    }

    private void checkControls() {
        pointer.clickAt("look.visible_seconds", 0.99, 0.5);
        expect("slider", ChatSettings.VISIBLE_SECONDS, 60);
        pointer.moveTo("look.visible_seconds");
        context.getInput().scroll(1);
        context.waitTick();
        expect("scrolling over a slider changes nothing", ChatSettings.VISIBLE_SECONDS, 60);

        pointer.click("page:time");
        pointer.waitFor("time.enabled");
        pointer.click("time.enabled");
        expect("toggle", ChatSettings.TIME_ENABLED, true);
        pointer.chooseLastOption("time.format");
        expect("choice", ChatSettings.TIME_FORMAT, "hh:mm a");

        typeColor("#FFAA00");
        expect("typed color", ChatSettings.TIME_COLOR, 0xFFAA00);
        context.takeScreenshot("settings-time");
        // Near the upper left corner of the picker, below the text box, every hue is almost white
        pointer.click("time.color.swatch");
        context.waitFor(mc -> pointer.find("time.color").height() > 40);
        context.takeScreenshot("settings-color");
        pointer.clickAt("time.color", 0.01, 0.42);
        int picked = get(ChatSettings.TIME_COLOR);
        Checks.check("picked color " + Integer.toHexString(picked), picked != 0xFFAA00 && (picked & 0xFF) > 0xD0);
    }

    private void checkUndoAndReset() {
        pointer.click("undo");
        pointer.click("undo");
        expect("undo works on one setting as one step", ChatSettings.TIME_FORMAT, "HH:mm");
        expect("undo leaves earlier changes", ChatSettings.TIME_ENABLED, true);

        pointer.waitFor("reset:time.enabled");
        pointer.click("reset:time.enabled");
        expect("reset", ChatSettings.TIME_ENABLED, false);
        pointer.waitForNo("reset:time.enabled");
        pointer.click("time.enabled");
        expect("toggle works after a reset", ChatSettings.TIME_ENABLED, true);
        typeColor("#55FF55");
    }

    private void checkSearch() {
        pointer.click("search");
        context.getInput().typeChars("repeats");
        pointer.waitFor("history.stack_range");
        Checks.check("search hides other settings", context.computeOnClient(mc -> pointer.find("time.color") == null));
        context.takeScreenshot("settings-search");
        pointer.clickAt("history.stack_range", 0.99, 0.5);
        expect("setting found by searching", ChatSettings.STACK_RANGE, 20);

        pointer.click("page:players");
        pointer.waitFor("players.pattern");
        pointer.click("players.pattern");
        context.getInput().typeChars("^(a");
        context.waitTicks(2);
        context.takeScreenshot("settings-players");
        context.getInput().typeChars(")");
        context.waitTick();
        expect("own pattern", ChatSettings.SENDER_PATTERN, "^(a)");
        pointer.scrollTo("players.highlight_name");
        pointer.click("players.highlight_name");
        expect("highlighting the own name", ChatSettings.HIGHLIGHT_NAME, true);
        pointer.moveBeside("players.name_sound");
        context.waitTicks(2);
        context.takeScreenshot("settings-own-name");
        pointer.scrollTo("players.pattern");
        pointer.waitFor("reset:players.pattern");
        pointer.click("reset:players.pattern");

        pointer.click("page:history");
        pointer.waitFor("history.size");
        context.takeScreenshot("settings-history");
        pointer.clickAt("history.size", 0.01, 0.5);
        expect("slider with steps", ChatSettings.HISTORY_SIZE, 100);
    }

    private void checkClosing() {
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(ChatOptionsScreen.class);
        Checks.passed("escape leads back to the chat options");

        Map<String, String> stored = stored();
        Checks.equal("settings are stored", context.computeOnClient(mc -> chat.settings().values(Layer.USER)), stored);
        Checks.equal("stored value", "100", stored.get("history.size"));
        Settings afterRestart = new Settings();
        afterRestart.load(Layer.USER, stored);
        Checks.equal("settings survive a restart", 0x55FF55, afterRestart.get(ChatSettings.TIME_COLOR));

        context.setScreen(() -> null);
        context.runOnClient(mc -> {
            ChatComponent component = mc.gui.hud.getChat();
            component.clearMessages(false);
            for (int index = 0; index < 150; index++) {
                component.addServerSystemMessage(Component.literal("Message " + index));
            }
            component.addServerSystemMessage(Component.literal("Again"));
            component.addServerSystemMessage(Component.literal("Again"));
        });
        Checks.equal("smaller history is applied", 100, chat.history().messages().size());
        Checks.equal("stacking is applied", 2, chat.history().messages().getLast().count());
        context.getInput().pressKey(options -> options.keyChat);
        context.waitForScreen(ChatScreen.class);
        context.waitTick();
        context.takeScreenshot("settings-applied");
        context.setScreen(() -> null);
    }

    /** The settings page has turned it on. */
    private void checkOwnName() {
        String name = context.computeOnClient(mc -> mc.getUser().getName());
        ChatMessage highlighted = context.computeOnClient(mc -> chat.pipeline().process(ChatMessage.received(
                ChatText.of("Alex: Hello " + name), MessageSource.SERVER, Instant.now(), new Sender(null, "Alex"),
                null, null
        )));
        Checks.check("the line with the own name has a color", highlighted.background() != null);
    }

    private void checkKeepingMessages() {
        int before = chat.history().messages().size();
        context.runOnClient(mc -> {
            chat.settings().set(Layer.USER, ChatSettings.CLEAR_ON_LEAVE, "false");
            mc.gui.hud.getChat().clearMessages(true);
        });
        Checks.equal("messages can be kept when leaving", before, chat.history().messages().size());
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        Checks.check("clearing by key always works", chat.history().messages().isEmpty());
    }

    /** Also covers opening without another screen, as the key does. */
    private void resetAll() {
        context.runOnClient(mc -> {
            settings().forEach(setting -> chat.settings().reset(Layer.USER, setting));
            chat.openSettings();
        });
        pointer.waitFor("look.visible_seconds");
        context.getInput().resizeWindow(1600, 900);
        context.waitTick();
        context.takeScreenshot("settings-large");
        context.getInput().resizeWindow(854, 480);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        Checks.equal("defaults are not stored", Map.of(), stored());
    }

    private void checkGerman() {
        switchLanguage("de_de");
        context.runOnClient(mc -> {
            chat.settings().set(Layer.USER, ChatSettings.STACK_RANGE, "5");
            chat.openSettings();
        });
        pointer.waitFor("page:history");
        context.takeScreenshot("settings-german-look");
        pointer.click("page:history");
        pointer.waitFor("reset:history.stack_range");
        context.takeScreenshot("settings-german-history");
        pointer.click("reset:history.stack_range");

        pointer.click("page:input");
        pointer.waitFor("link:shortcodes");
        context.takeScreenshot("settings-german-input");
        pointer.scrollTo("link:shortcodes");
        pointer.click("link:shortcodes");
        pointer.waitFor("defaults");
        context.takeScreenshot("shortcodes-german");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);

        pointer.waitFor("link:filters");
        pointer.click("link:filters");
        pointer.waitFor("new");
        pointer.click("new");
        pointer.waitFor("text");
        context.takeScreenshot("filter-german");
        pointer.scrollTo("notice");
        context.takeScreenshot("filter-german-middle");
        pointer.scrollTo("delete");
        pointer.click("delete");
        pointer.waitFor("new");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        pointer.waitFor("link:filters");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        context.runOnClient(mc -> TabEditor.open(
                chat.screens(), chat.layout(), chat.history(), chat.filters(), chat::openFilters, I18n::get,
                chat.measurer(), chat.layout().layout().tabs().getFirst().id()
        ));
        pointer.waitFor("name");
        context.takeScreenshot("tab-german");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        new ServerCheck(context, chat).offer();
        context.waitTick();
        context.runOnClient(mc -> {
            if (mc.gui.screen() == null) chat.openServerConfig();
        });
        pointer.waitFor("accept");
        context.takeScreenshot("server-german");
        pointer.click("accept");
        context.waitFor(mc -> mc.gui.screen() == null);
        context.runOnClient(mc -> chat.openSettings());
        pointer.waitFor("page:profile");
        context.waitTick();
        pointer.click("page:profile");
        pointer.waitFor("profile:delete");
        context.takeScreenshot("profile-server-german");
        pointer.scrollTo("profile:delete");
        pointer.click("profile:delete");
        pointer.click("profile:delete");
        pointer.waitForNo("profile:delete");
        context.takeScreenshot("profile-standard-german");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(mc -> mc.gui.screen() == null);
        switchLanguage("en_us");
        Checks.passed("settings open in German");
    }

    private void switchLanguage(String code) {
        CompletableFuture<Void> reloaded = context.computeOnClient(mc -> {
            mc.options.languageCode = code;
            mc.getLanguageManager().setSelected(code);
            return mc.reloadResourcePacks();
        });
        context.waitFor(mc -> reloaded.isDone() && mc.gui.overlay() == null);
    }

    private void checkTranslations() {
        JsonObject english = language("en_us");
        JsonObject german = language("de_de");
        Checks.equal("both languages have the same texts", english.keySet(), german.keySet());
        Checks.check("every setting has a name and a description", settings().stream().allMatch(setting ->
                english.has("advancedchat.setting." + setting.key())
                && english.has("advancedchat.setting." + setting.key() + ".description")));
    }

    private JsonObject language(String name) {
        String path = "/assets/advancedchat-next/lang/" + name + ".json";
        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(AdvancedChat.class.getResourceAsStream(path)), StandardCharsets.UTF_8
        )) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void typeColor(String color) {
        context.runOnClient(mc -> {
            ParentUIComponent row = (ParentUIComponent) ((ParentUIComponent) pointer.find("time.color")).children().getFirst();
            row.children().getFirst().id("time.color.swatch");
            row.children().getLast().id("time.color.text");
        });
        pointer.click("time.color.text");
        context.getInput().pressKey(InputConstants.KEY_END);
        for (int index = 0; index < color.length(); index++) {
            context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        }
        context.getInput().typeChars(color);
        context.waitTick();
    }

    private List<Setting<?>> settings() {
        return ChatSettings.PAGES.stream().<Setting<?>>flatMap(page -> page.settings().stream()).toList();
    }

    private Map<String, String> stored() {
        try {
            return new SettingsFile(
                    FabricLoader.getInstance().getConfigDir().resolve("advancedchat-next/settings.json")
            ).read();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void expect(String name, Setting<?> setting, Object value) {
        Checks.equal(name, value, get(setting));
    }

    private <T> T get(Setting<T> setting) {
        return context.computeOnClient(mc -> chat.settings().get(setting));
    }

}
