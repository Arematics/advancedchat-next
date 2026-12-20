package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import com.arematics.advancedchat.api.platform.Servers;
import com.arematics.advancedchat.api.platform.Servers.Server;
import com.arematics.advancedchat.api.platform.Translator;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.api.ui.UiNode.Look;
import com.arematics.advancedchat.api.ui.UiNode.Picker.Option;
import com.arematics.advancedchat.api.ui.UiView;
import com.arematics.advancedchat.core.ui.Form;
import org.jetbrains.annotations.NotNull;

/** Part of the settings: chooses a profile and manages the one that is used. */
public class ProfilePage {

    /** Start of all ids. */
    public static final String PREFIX = "profile:";

    private static final String CHOICE = PREFIX + "choice";
    private static final String FAVORITE = PREFIX + "favorite";
    private static final String NAME = PREFIX + "name";
    private static final String SERVER = PREFIX + "server";
    private static final String RESET = PREFIX + "reset";
    private static final String DELETE = PREFIX + "delete";
    private static final String CREATE = PREFIX + "create";
    private static final String SERVERS = PREFIX + "servers";
    private static final String DUPLICATE = PREFIX + "duplicate";
    private static final int NAMED_SERVERS = 3;

    private final Profiles profiles;
    private final Form form;
    private final Translator translator;
    private final Servers servers;
    private final Runnable openSetup;
    private final Runnable openServers;
    private String confirming = "";

    /**
     * @param openSetup   shows what the current server suggests
     * @param openServers chooses where the current profile is used
     */
    public ProfilePage(
            @NotNull Profiles profiles,
            @NotNull Servers servers,
            @NotNull Translator translator,
            @NotNull Runnable openSetup,
            @NotNull Runnable openServers
    ) {
        this.profiles = profiles;
        this.servers = servers;
        this.form = new Form("advancedchat.profile", translator);
        this.translator = translator;
        this.openSetup = openSetup;
        this.openServers = openServers;
    }

    /** @return name the player sees */
    public static @NotNull String nameOf(@NotNull Profile profile, @NotNull Translator translator) {
        return profile.isStandard() ? translator.translate("advancedchat.profile.standard") : profile.name();
    }

    /** @return name that only this profile has in the list */
    static @NotNull String listedName(
            @NotNull Profiles profiles,
            @NotNull Profile profile,
            @NotNull Translator translator
    ) {
        List<String> ids = profiles.all().stream().map(Profile::id).toList();
        return names(profiles, translator).get(ids.indexOf(profile.id()));
    }

    /** @return all profiles, favorites first, and a button for a new one */
    public @NotNull UiNode choice() {
        List<String> names = names(profiles, translator);
        List<Profile> all = profiles.all();
        List<Option> options = new ArrayList<>();
        for (int index = 0; index < all.size(); index++) {
            options.add(new Option(names.get(index), profiles.isFavorite(all.get(index))));
        }
        options.sort(Comparator.comparing(option -> !option.favorite()));
        String active = names.get(all.indexOf(profiles.active()));
        return new UiNode.Picker(CHOICE, options, active, FAVORITE, CREATE, ChatText.of(form.text("create")));
    }

    public @NotNull UiNode content() {
        Profile active = profiles.active();
        ServerSource server = active.server();
        List<UiNode> rows = new ArrayList<>();
        if (!active.isStandard()) {
            String from = server == null ? form.text("name.description") : form.text("name.server", server.address());
            rows.add(row(form.text("name"), from, new UiNode.TextInput(NAME, active.name(), Profile.MAX_NAME, "")));
        }
        rows.add(row(form.text("servers"), serverNames(), button(SERVERS, "servers.choose", Look.NORMAL)));
        boolean isOffered = active.equals(profiles.profile());
        if (isOffered || profiles.latest() != null && profiles.profile() == null) {
            String key = isOffered ? "server" : "offer";
            rows.add(row(form.text(key), form.text(key + ".description"), button(SERVER, "view", Look.NORMAL)));
        }
        String duplicate = server == null ? "duplicate.description" : "duplicate.server";
        rows.add(row(form.text("duplicate"), form.text(duplicate), button(DUPLICATE, "duplicate.button", Look.NORMAL)));
        String reset = server == null ? "reset.description" : "reset.server";
        rows.add(row(form.text("reset"), form.text(reset), question(RESET)));
        if (!active.isStandard()) {
            rows.add(row(form.text("delete"), form.text("delete.description"), question(DELETE)));
        }
        return new UiNode.Group(Direction.COLUMN, true, rows);
    }

    /** @return whether the player has to look at this page, since something waits for a decision */
    public boolean isWaiting() {
        return profiles.isUndecided();
    }

    /** A question is only open as long as the player looks at it. */
    public void forgetQuestion() {
        confirming = "";
    }

    /**
     * @param view where the page is shown
     * @return whether something else is shown now
     */
    public boolean onClick(@NotNull String id, @NotNull UiView view) {
        String before = confirming;
        boolean asks = (id.equals(RESET) || id.equals(DELETE)) && !before.equals(id);
        confirming = asks ? id : "";
        if (asks) {
            // Only the buttons, otherwise the list would jump back to its start
            if (!before.isEmpty()) view.replace(before, questionButton(before));
            view.replace(id, questionButton(id));
            return false;
        }
        switch (id) {
            case SERVER -> openSetup.run();
            case SERVERS -> openServers.run();
            case CREATE -> profiles.create(newName());
            case DUPLICATE -> profiles.duplicate(copyName());
            case RESET -> profiles.reset();
            case DELETE -> profiles.delete();
            default -> {
                // Nothing else can be clicked
            }
        }
        return true;
    }

    public void onChange(@NotNull String id, @NotNull String value) {
        if (id.equals(NAME)) profiles.rename(value);
        if (!id.equals(CHOICE) && !id.equals(FAVORITE)) return;

        int index = names(profiles, translator).indexOf(value);
        if (index < 0) return;

        Profile profile = profiles.all().get(index);
        if (id.equals(CHOICE)) {
            profiles.select(profile);
        } else {
            profiles.toggleFavorite(profile);
        }
    }

    /** @return whether the rows are different after this change */
    public boolean isChoice(@NotNull String id) {
        return id.equals(CHOICE);
    }

    public boolean isCreate(@NotNull String id) {
        return id.equals(CREATE);
    }

    /** Names may be the same, but the player has to see which one is meant. */
    private static List<String> names(Profiles profiles, Translator translator) {
        List<String> names = new ArrayList<>();
        profiles.all().forEach(profile -> {
            String name = nameOf(profile, translator);
            String unique = name;
            for (int number = 2; names.contains(unique); number++) unique = name + " (" + number + ")";
            names.add(unique);
        });
        return names;
    }

    private String serverNames() {
        List<String> used = ServersScreen.known(profiles, servers, translator).stream()
                .filter(server -> profiles.usedOn(server.address()).id().equals(profiles.active().id()))
                .map(Server::name)
                .toList();
        // Where the player is right now always belongs to the current profile, so there is at least one
        String names = String.join(", ", used.subList(0, Math.min(used.size(), NAMED_SERVERS)));
        int more = used.size() - NAMED_SERVERS;
        return more > 0 ? names + ", " + form.text("servers.more", more) : names;
    }

    private String copyName() {
        String name = form.text("copy_name", nameOf(profiles.active(), translator));
        return name.substring(0, Math.min(name.length(), Profile.MAX_NAME)).strip();
    }

    private String newName() {
        List<String> names = names(profiles, translator);
        int number = names.size() + 1;
        while (names.contains(form.text("new_name", number))) number++;
        return form.text("new_name", number);
    }

    /** It cannot be undone, so the first press only asks. */
    private UiNode question(String id) {
        return new UiNode.Slot(id, questionButton(id));
    }

    private UiNode questionButton(String id) {
        if (confirming.equals(id)) return button(id, "confirm", Look.DANGER);
        return button(id, id.equals(RESET) ? "reset.button" : "delete.button", Look.NORMAL);
    }

    private UiNode button(String id, String key, Look look) {
        return new UiNode.Button(id, ChatText.of(form.text(key)), look);
    }

    private UiNode row(String name, String description, UiNode control) {
        ChatText label = ChatText.of(name + "\n").append(ChatText.of(description, Form.DESCRIPTION));
        return new UiNode.Card(new UiNode.Group(Direction.ROW, false, List.of(new UiNode.Label(label), control)));
    }

}
