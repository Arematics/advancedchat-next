package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.arematics.advancedchat.api.platform.Canvas;
import com.arematics.advancedchat.api.platform.Servers;
import com.arematics.advancedchat.api.platform.Servers.Server;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.text.TextStyle;
import com.arematics.advancedchat.api.ui.Palette;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Chooses the servers the current profile is used on. Every server has one profile, so choosing it takes it over. */
public class ServersScreen implements UiHandler {

    private static final String PREFIX = "server:";
    private static final String ROW = "row:";
    private static final int ICON_SIZE = 20;
    private static final int STATE_WIDTH = 76;
    private static final int PLACEHOLDER = 0x30FFFFFF;

    private final Profiles profiles;
    private final Translator translator;
    private final Form form;
    private final Runnable onChange;
    private final List<Server> servers;
    private UiView view;

    private ServersScreen(Profiles profiles, Servers servers, Translator translator, Runnable onChange) {
        this.profiles = profiles;
        this.translator = translator;
        this.form = new Form("advancedchat.servers", translator);
        this.onChange = onChange;
        this.servers = known(profiles, servers, translator);
    }

    /** @param onChange called after a server was chosen or given up */
    public static void open(
            @NotNull UiScreens screens,
            @NotNull Profiles profiles,
            @NotNull Servers servers,
            @NotNull Translator translator,
            @NotNull Runnable onChange
    ) {
        ServersScreen screen = new ServersScreen(profiles, servers, translator, onChange);
        String title = screen.form.text("title", ProfilePage.listedName(profiles, profiles.active(), translator));
        screen.view = screens.open(ChatText.of(title), screen.content(), screen);
    }

    /** @return single player, the saved servers and others with a profile, for example after a direct connection */
    static @NotNull List<Server> known(
            @NotNull Profiles profiles,
            @NotNull Servers servers,
            @NotNull Translator translator
    ) {
        Map<String, Server> known = new LinkedHashMap<>();
        String singlePlayer = translator.translate("advancedchat.servers.single_player");
        known.put(Profiles.NO_SERVER, new Server(singlePlayer, Profiles.NO_SERVER, null));
        servers.list().forEach(server -> known.putIfAbsent(server.address(), server));
        List<String> others = new ArrayList<>(profiles.assigned());
        others.add(profiles.address());
        others.stream().sorted().forEach(address -> known.putIfAbsent(address, new Server(address, address, null)));
        return List.copyOf(known.values());
    }

    @Override
    public void onClick(@NotNull String id) {
    }

    @Override
    public void onChange(@NotNull String id, @NotNull String value) {
        servers.stream().filter(server -> id.equals(PREFIX + server.address())).findFirst().ifPresent(server -> {
            profiles.assign(server.address(), Boolean.parseBoolean(value));
            view.replace(ROW + server.address(), row(server));
            onChange.run();
        });
    }

    private UiNode content() {
        List<UiNode> rows = servers.stream()
                .<UiNode>map(server -> new UiNode.Slot(ROW + server.address(), row(server)))
                .toList();
        return new UiNode.Group(Direction.COLUMN, false, List.of(
                new UiNode.Label(ChatText.of(form.text("intro"), Form.DESCRIPTION)),
                new UiNode.Group(Direction.COLUMN, true, rows)
        ));
    }

    private UiNode row(Server server) {
        Profile used = profiles.usedOn(server.address());
        boolean isSinglePlayer = server.address().equals(Profiles.NO_SERVER);
        String place = isSinglePlayer ? form.text("single_player.description") : server.address();
        ChatText label = ChatText.of(server.name() + "\n").append(ChatText.of(place, Form.DESCRIPTION));
        if (!isActive(used)) {
            String name = ProfilePage.listedName(profiles, used, translator);
            label = label.append(ChatText.of("\n" + form.text("used_by", name), TextStyle.EMPTY));
        }
        UiNode icon = new UiNode.Sized(ICON_SIZE, new UiNode.Drawing(
                ICON_SIZE, (canvas, width, height) -> drawIcon(canvas, server, width, height)
        ));
        return new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(
                icon, new UiNode.Label(label), control(server, used)
        )));
    }

    /** Where nothing can be changed, the player sees why. */
    private UiNode control(Server server, Profile used) {
        String address = server.address();
        if (!isActive(used) || profiles.canGiveUp(address)) {
            return new UiNode.Toggle(PREFIX + address, ChatText.EMPTY, isActive(used));
        }
        String state = address.equals(profiles.address()) ? "here" : "automatic";
        return new UiNode.Sized(STATE_WIDTH, new UiNode.Label(ChatText.of(form.text(state), Form.DESCRIPTION)));
    }

    private boolean isActive(Profile profile) {
        return profile.id().equals(profiles.active().id());
    }

    private void drawIcon(Canvas canvas, Server server, int width, int height) {
        if (server.icon() != null) {
            canvas.picture(server.icon(), 0, 0, width, height);
            return;
        }
        canvas.box(0, 0, width, height, 3, PLACEHOLDER);
        if (server.name().isEmpty()) return;

        String letter = server.name().substring(0, server.name().offsetByCodePoints(0, 1));
        canvas.label(letter, width / 2 - 2, height / 2 - 4, Palette.MUTED_TEXT);
    }

}
