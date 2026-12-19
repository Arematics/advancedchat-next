package com.arematics.advancedchat.app;

import java.util.List;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import com.mojang.blaze3d.Blaze3D;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.NotNull;

/**
 * Asks to remove the modules of the old AdvancedChat. Both change the same parts of the game, so this mod stays out of the
 * way until they are gone.
 */
class OldVersions implements UiHandler {

    /** The old modules and their forks are called advancedchatcore, advancedchathud and so on. */
    private static final String OLD_PREFIX = "advancedchat";
    private static final String NEW_PREFIX = "advancedchat-";

    private static final String FOLDER = "folder";
    private static final String QUIT = "quit";
    private static final String CONTINUE = "continue";

    private final Minecraft minecraft;
    private final List<String> names;
    private final Form form = new Form("advancedchat.old", I18n::get);
    private UiView view;

    OldVersions(@NotNull Minecraft minecraft, @NotNull List<String> names) {
        this.minecraft = minecraft;
        this.names = names;
    }

    /** @return names of the old modules that are installed */
    static @NotNull List<String> find() {
        return FabricLoader.getInstance().getAllMods().stream()
                .map(mod -> mod.getMetadata())
                .filter(mod -> mod.getId().startsWith(OLD_PREFIX) && !mod.getId().startsWith(NEW_PREFIX))
                .map(mod -> mod.getName() + " " + mod.getVersion().getFriendlyString())
                .sorted()
                .toList();
    }

    void open(@NotNull UiScreens screens) {
        view = screens.open(ChatText.of(form.text("title")), content(), this);
    }

    @Override
    public void onClick(@NotNull String id) {
        switch (id) {
            case FOLDER -> Blaze3D.openPath(FabricLoader.getInstance().getGameDir().resolve("mods"));
            case QUIT -> minecraft.stop();
            default -> view.close();
        }
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
    }

    private UiNode content() {
        ChatText found = ChatText.of(form.text("found") + "\n")
                .append(ChatText.of(String.join("\n", names), Form.DESCRIPTION));
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Label(ChatText.of(form.text("explanation"))),
                new UiNode.Group(Direction.COLUMN, true, List.of(new UiNode.Card(new UiNode.Label(found)))),
                new UiNode.Label(ChatText.of(form.text("hint"), Form.DESCRIPTION)),
                new UiNode.Group(Direction.ROW, false, List.of(
                        button(FOLDER, Look.MAIN), button(QUIT, Look.NORMAL), button(CONTINUE, Look.QUIET)
                ))
        ));
    }

    private UiNode button(String id, Look look) {
        return new UiNode.Button(id, ChatText.of(form.text(id)), look);
    }

}
