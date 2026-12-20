package com.arematics.advancedchat.core.profile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;
import com.arematics.advancedchat.core.filter.ChatFilter;
import com.arematics.advancedchat.core.layout.Layout;
import com.arematics.advancedchat.core.server.ServerConfig;
import com.arematics.advancedchat.core.server.ServerLink;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Knows all profiles and which one is used. Every server remembers its own choice. What a server suggests becomes a
 * profile after the player has accepted it, and is used there until the player chooses another one.
 */
public class Profiles implements ServerLink.Receiver {

    /** Single player and the menus count as one server. */
    static final String NO_SERVER = "";

    private final List<Profile> profiles;
    private final Map<String, ServerMemory> servers;
    private final Set<String> favorites;
    private final Listener listener;
    private String address = NO_SERVER;
    private @Nullable ServerConfig offer;
    private Profile active;
    private boolean joined;
    private boolean joining;
    private boolean asking;

    public Profiles(@NotNull ProfileData stored, @NotNull Listener listener) {
        this.profiles = new ArrayList<>(stored.profiles());
        this.servers = new HashMap<>(stored.servers());
        this.favorites = new HashSet<>(stored.favorites());
        this.listener = listener;
        this.active = usedOn(address);
    }

    public @NotNull List<Profile> all() {
        return List.copyOf(profiles);
    }

    public @NotNull Profile active() {
        return active;
    }

    public boolean isFavorite(@NotNull Profile profile) {
        return favorites.contains(profile.id());
    }

    public void toggleFavorite(@NotNull Profile profile) {
        if (!favorites.remove(profile.id())) favorites.add(profile.id());
        save();
    }

    /** @return the profile that is used now, or null if there are no favorites */
    public @Nullable Profile selectNextFavorite() {
        List<Profile> marked = profiles.stream().filter(this::isFavorite).toList();
        if (marked.isEmpty()) return null;

        select(marked.get((marked.indexOf(active) + 1) % marked.size()));
        return active;
    }

    /** Uses the profile on this server from now on. */
    public void select(@NotNull Profile profile) {
        choose(address, profile);
        refresh();
    }

    /**
     * Uses the current profile on another server, or leaves it to what is used there by itself. Where the player is
     * right now only {@link #select} changes something, otherwise the current profile would be another one.
     */
    public void assign(@NotNull String address, boolean use) {
        if (address.equals(this.address)) return;

        if (use) {
            choose(address, active);
        } else {
            remember(address, memory(address).withChosen(null));
        }
    }

    /** @return the one profile that is used on this server */
    public @NotNull Profile usedOn(@NotNull String address) {
        String chosen = memory(address).chosen();
        return profiles.stream()
                .filter(profile -> profile.id().equals(chosen))
                .findFirst().orElseGet(() -> usedByItself(address));
    }

    /** @return whether another profile would be used on this server without the choice of the player */
    public boolean canGiveUp(@NotNull String address) {
        return !address.equals(this.address) && !usedByItself(address).id().equals(active.id());
    }

    /** @return addresses that have a profile for a reason, not only because every server needs one */
    public @NotNull Set<String> assigned() {
        Set<String> assigned = new HashSet<>();
        servers.forEach((address, memory) -> {
            if (memory.chosen() != null || byConfig(address, memory.offered()) != null) assigned.add(address);
        });
        return assigned;
    }

    private void choose(String address, Profile profile) {
        ServerSource server = profile.server();
        ServerMemory memory = memory(address);
        boolean offered = server != null && server.address().equals(address)
                && server.config().id().equals(memory.offered());
        remember(address, memory.withChosen(offered ? null : profile.id()));
    }

    /** Adds a new profile without any changes and uses it. */
    public void create(@NotNull String name) {
        add(Profile.create(name));
    }

    /** Adds a copy of the current profile and uses it here. All other servers stay with the original. */
    public void duplicate(@NotNull String name) {
        add(active.copy(name));
    }

    private void add(Profile created) {
        profiles.add(created);
        select(created);
    }

    public void rename(@NotNull String name) {
        if (!name.isBlank() && !active.isStandard()) change(profile -> profile.withName(name.strip()));
    }

    /** Back to how the server wants it, or to the defaults if it is not from a server. */
    public void reset() {
        put(active.reset());
        refresh();
    }

    /** Deletes the profile that is used. Its server does not ask again, but it can still be accepted. */
    public void delete() {
        if (active.isStandard()) return;

        ServerSource server = active.server();
        profiles.remove(active);
        favorites.remove(active.id());
        if (server != null) {
            servers.put(server.address(), memory(server.address()).withDeclined(server.config().id(), true));
        }
        servers.replaceAll((address, memory) ->
                active.id().equals(memory.chosen()) ? memory.withChosen(null) : memory);
        save();
        refresh();
    }

    public void setSettings(@NotNull Map<String, String> settings) {
        change(profile -> profile.withSettings(settings));
    }

    public void setLayout(@NotNull Layout layout) {
        change(profile -> profile.withLayout(layout));
    }

    public void setFilters(@NotNull List<ChatFilter> filters) {
        change(profile -> profile.withFilters(filters));
    }

    /** Uses what is known about the server right away, so the chat does not change again when its message arrives. */
    public void join(@NotNull String address) {
        this.address = address;
        this.joined = true;
        this.joining = true;
        forgetOffer();
        refresh();
    }

    /** May be called again and again. */
    public void leave() {
        if (!joined) return;

        joined = false;
        address = NO_SERVER;
        forgetOffer();
        refresh();
    }

    @Override
    public void receive(@NotNull ServerConfig config) {
        if (!joined) return;

        boolean atJoin = joining;
        joining = false;
        offer = config;
        asking = false;
        remember(memory().withOffered(config.id()));

        Profile profile = profile();
        if (profile != null && profile.server().autoUpdate() && isUpdateAvailable()) {
            // Also an update the player has seen and left alone, since auto update may have been turned on later
            String logo = config.theme().logo();
            boolean newLogo = logo != null && !logo.equals(profile.server().config().theme().logo());
            update(profile, config, true, false, isLogoAllowed(config));
            refresh();
            if (active.id().equals(profile.id())) listener.updated(config, newLogo);
            return;
        }
        refresh();

        boolean isNew = profile == null
                ? !memory().declined().contains(config.id())
                : profile.equals(active) && !config.revision().equals(profile.server().seen());
        if (!isNew) return;
        // A screen in the middle of the game would be in the way, so it waits for the next time
        if (atJoin) {
            asking = true;
        } else {
            listener.offered(config, profile != null);
        }
    }

    @Override
    public void receiveNothing() {
        if (!joined) return;

        joining = false;
        forgetOffer();
        remember(memory().withOffered(null));
        refresh();
    }

    /** @return true once, when the player should be asked now */
    public boolean takeQuestion() {
        if (!asking) return false;

        asking = false;
        Profile profile = profile();
        if (profile != null && offer != null) {
            replace(profile, profile.withServer(profile.server().withSeen(offer.revision())));
        }
        return true;
    }

    /**
     * Makes a profile out of what the server suggests, or updates the one there is, and uses it.
     *
     * @param shown       what the player has agreed to; there may be a newer version by now
     * @param keepChanges whether changes of the player survive
     * @param showLogo    whether the player has agreed to the logo of this version
     */
    public void accept(@NotNull ServerConfig shown, boolean autoUpdate, boolean keepChanges, boolean showLogo) {
        ServerConfig latest = latest();
        if (latest == null || !latest.id().equals(shown.id())) return;

        ServerConfig config = autoUpdate ? latest : shown;
        boolean sameLogo = Objects.equals(shown.theme().logo(), config.theme().logo());
        Profile profile = profile();
        if (profile == null) {
            profiles.add(Profile.create(
                    new ServerSource(address, config, autoUpdate, config.revision(), showLogo && sameLogo)
            ));
        } else {
            update(profile, config, autoUpdate, keepChanges, showLogo && sameLogo);
        }
        remember(memory().withDeclined(config.id(), false).withChosen(null));
        refresh();
    }

    /** The player does not want what the server suggests. */
    public void decline() {
        ServerConfig config = latest();
        if (config != null && profile() == null) remember(memory().withDeclined(config.id(), true));
    }

    public void setAutoUpdate(boolean autoUpdate) {
        Profile profile = profile();
        if (profile != null) replace(profile, profile.withServer(profile.server().withAutoUpdate(autoUpdate)));
    }

    /** Only counts for the logo that was shown to the player. An update may bring another one, it needs a new yes. */
    public void setShowLogo(@NotNull ServerConfig shown, boolean showLogo) {
        Profile profile = profile();
        if (profile == null) return;
        if (!Objects.equals(shown.theme().logo(), profile.server().config().theme().logo())) return;

        put(profile.withServer(profile.server().withLogo(showLogo)));
        refresh();
    }

    /** @return whether the player has agreed to exactly this logo */
    public boolean isLogoAllowed(@NotNull ServerConfig config) {
        Profile profile = profile();
        String logo = config.theme().logo();
        return logo != null && profile != null && profile.server().showLogo()
                && logo.equals(profile.server().config().theme().logo());
    }

    /** @return address of the current server, or an empty text */
    public @NotNull String address() {
        return address;
    }

    /** @return what the server offers, or what is known about it until it answers; null if there is nothing */
    public @Nullable ServerConfig latest() {
        if (offer != null) return offer;

        Profile profile = byConfig(memory().offered());
        return !joined || profile == null ? null : profile.server().config();
    }

    /** @return the profile made out of {@link #latest()}, or null if the player has not accepted it */
    public @Nullable Profile profile() {
        ServerConfig latest = latest();
        return latest == null ? null : byConfig(latest.id());
    }

    public boolean isUpdateAvailable() {
        Profile profile = profile();
        // A newer mod understands more of the same revision, so the content decides
        return profile != null && offer != null && !offer.equals(profile.server().config());
    }

    /** @return whether the server suggests something the player has not decided about */
    public boolean isUndecided() {
        ServerConfig latest = latest();
        return latest != null && profile() == null && !memory().declined().contains(latest.id());
    }

    private void update(Profile profile, ServerConfig config, boolean autoUpdate, boolean keep, boolean showLogo) {
        Map<String, String> settings = new HashMap<>(profile.settings());
        // What the server has no say in stays in any case
        if (!keep) settings.keySet().removeAll(config.settings().keySet());

        Layout layout = ServerTabs.merge(profile.layout(), profile.server().config(), config, keep);
        ServerSource server = new ServerSource(address, config, autoUpdate, config.revision(), showLogo);
        put(profile.withSettings(settings).withLayout(layout).withServer(server));
    }

    private Profile usedByItself(String address) {
        Profile server = byConfig(address, memory(address).offered());
        return server == null ? profiles.getFirst() : server;
    }

    private @Nullable Profile byConfig(@Nullable String config) {
        return byConfig(address, config);
    }

    private @Nullable Profile byConfig(String address, @Nullable String config) {
        return profiles.stream()
                .filter(profile -> profile.server() != null && profile.server().address().equals(address)
                                   && profile.server().config().id().equals(config))
                .findFirst().orElse(null);
    }

    /** Tells the listener if something else is used now. */
    private void refresh() {
        Profile resolved = usedOn(address);
        if (resolved.equals(active)) return;

        active = resolved;
        listener.use(active);
    }

    private void change(UnaryOperator<Profile> change) {
        replace(active, change.apply(active));
    }

    /** Whoever changes it this way uses the change already. */
    private void replace(Profile before, Profile changed) {
        if (before.equals(changed)) return;

        put(changed);
        if (active.id().equals(changed.id())) active = changed;
    }

    private void put(Profile changed) {
        profiles.replaceAll(profile -> profile.id().equals(changed.id()) ? changed : profile);
        save();
    }

    private ServerMemory memory() {
        return memory(address);
    }

    private ServerMemory memory(String address) {
        return servers.getOrDefault(address, ServerMemory.EMPTY);
    }

    private void remember(ServerMemory memory) {
        remember(address, memory);
    }

    private void remember(String address, ServerMemory memory) {
        servers.put(address, memory);
        save();
    }

    private void save() {
        listener.save(new ProfileData(profiles, servers, favorites));
    }

    private void forgetOffer() {
        offer = null;
        asking = false;
    }

    public interface Listener {

        void use(@NotNull Profile profile);

        /** May be called although nothing is different. */
        void save(@NotNull ProfileData data);

        /**
         * A new version was used without asking.
         *
         * @param newLogo whether it has another logo, which stays hidden until the player agrees
         */
        void updated(@NotNull ServerConfig config, boolean newLogo);

        /**
         * Something new is there while the player is in the middle of the game.
         *
         * @param update false if the player has never seen this configuration
         */
        void offered(@NotNull ServerConfig config, boolean update);

    }

}
