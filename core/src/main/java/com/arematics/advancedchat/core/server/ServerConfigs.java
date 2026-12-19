package com.arematics.advancedchat.core.server;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import com.arematics.advancedchat.core.layout.Layout;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the configuration of the current server up to date. Nothing of it is used before the player has accepted it, and
 * the own settings, tabs and filters come back after leaving.
 */
public class ServerConfigs {

    private final Map<String, KnownServer> servers;
    private final Supplier<Layout> ownLayout;
    private final Listener listener;
    private @Nullable String address;
    private @Nullable ServerConfig offer;
    private @Nullable ServerProfile active;
    private boolean joining;
    private boolean asking;

    /** @param ownLayout tabs and windows the player uses everywhere else */
    public ServerConfigs(
            @NotNull Map<String, KnownServer> servers,
            @NotNull Supplier<Layout> ownLayout,
            @NotNull Listener listener
    ) {
        this.servers = new HashMap<>(servers);
        this.ownLayout = ownLayout;
        this.listener = listener;
    }

    /** Uses what is known about the server right away, so the chat does not change again when its message arrives. */
    public void join(@NotNull String address) {
        this.address = address;
        this.offer = null;
        this.joining = true;
        this.asking = false;
        activate(known().profile(known().current()));
    }

    /** May be called again and again. */
    public void leave() {
        if (address == null) return;

        address = null;
        offer = null;
        asking = false;
        activate(null);
    }

    /** The server says which configuration is meant for this player. */
    public void receive(@NotNull ServerConfig config) {
        if (address == null) return;

        boolean atJoin = joining;
        joining = false;
        offer = config;
        asking = false;
        save(known().withCurrent(config.id()));

        ServerProfile profile = profile();
        if (profile != null && profile.accepted() && profile.autoUpdate() && isUpdate(profile)) {
            // Also an update the player has seen and left alone, since auto update may have been turned on later
            String logo = config.theme().logo();
            boolean newLogo = logo != null && !logo.equals(profile.config().theme().logo());
            use(config, true, false, profile.allowedLogo());
            listener.updated(config, newLogo);
            return;
        }
        activate(profile);

        boolean isNew = profile == null || profile.accepted() && !config.revision().equals(profile.seen());
        if (!isNew) return;
        // A screen in the middle of the game would be in the way, so it waits for the next time
        if (atJoin) {
            asking = true;
        } else {
            listener.offered(config, profile != null);
        }
    }

    /** The server has nothing for this player any more. */
    public void receiveNothing() {
        if (address == null) return;

        joining = false;
        offer = null;
        asking = false;
        save(known().withCurrent(null));
        activate(null);
    }

    /** @return true once, when the player should be asked now */
    public boolean takeQuestion() {
        if (!asking) return false;

        asking = false;
        ServerProfile profile = profile();
        if (profile != null && offer != null) replace(profile.withSeen(offer.revision()));
        return true;
    }

    /**
     * @param shown       what the player has agreed to; there may be a newer version by now
     * @param keepChanges whether changes of the player survive
     * @param showLogo    whether the player has agreed to the logo of this version
     */
    public void accept(@NotNull ServerConfig shown, boolean autoUpdate, boolean keepChanges, boolean showLogo) {
        ServerConfig latest = latest();
        if (latest == null || !latest.id().equals(shown.id())) return;

        use(autoUpdate ? latest : shown, autoUpdate, keepChanges, showLogo ? shown.theme().logo() : null);
    }

    /** Also stops using a configuration that was accepted before. */
    public void decline() {
        ServerConfig config = latest();
        if (config == null) return;

        store(ServerProfile.declined(config));
        activate(null);
    }

    public void setAutoUpdate(boolean autoUpdate) {
        ServerProfile profile = profile();
        if (profile != null && profile.accepted()) replace(profile.withAutoUpdate(autoUpdate));
    }

    /** Only counts for the logo that was shown to the player. An update may bring another one, it needs a new yes. */
    public void setShowLogo(@NotNull ServerConfig shown, boolean showLogo) {
        ServerProfile profile = profile();
        if (profile == null || !profile.accepted()) return;
        if (!Objects.equals(shown.theme().logo(), profile.config().theme().logo())) return;

        ServerProfile changed = profile.withLogo(showLogo);
        store(changed);
        activate(changed);
    }

    /** @return whether the player has agreed to exactly this logo */
    public boolean isLogoAllowed(@NotNull ServerConfig config) {
        ServerProfile profile = profile();
        String allowed = profile == null ? null : profile.allowedLogo();
        return allowed != null && allowed.equals(config.theme().logo());
    }

    /** The player has changed settings the server has a say in. */
    public void setChanges(@NotNull Map<String, String> changes) {
        if (active != null && !active.changes().equals(changes)) replace(active.withChanges(changes));
    }

    /** @return false if the layout belongs to the player and not to this server */
    public boolean setLayout(@NotNull Layout layout) {
        if (active == null || active.layout() == null) return false;

        if (!layout.equals(active.layout())) replace(active.withLayout(layout));
        return true;
    }

    /** @return address of the current server, or an empty text */
    public @NotNull String address() {
        return address == null ? "" : address;
    }

    /** @return what the server offers, or what is known about it until it answers; null if there is nothing */
    public @Nullable ServerConfig latest() {
        if (offer != null) return offer;
        return active == null ? null : active.config();
    }

    /** @return decision of the player about {@link #latest()}, or null if there is none yet */
    public @Nullable ServerProfile profile() {
        ServerConfig latest = latest();
        return latest == null ? null : known().profile(latest.id());
    }

    public boolean isUpdateAvailable() {
        ServerProfile profile = profile();
        return profile != null && profile.accepted() && isUpdate(profile);
    }

    private boolean isUpdate(ServerProfile profile) {
        return offer != null && !offer.revision().equals(profile.config().revision());
    }

    private void use(ServerConfig config, boolean autoUpdate, boolean keepChanges, @Nullable String allowedLogo) {
        ServerProfile before = known().profile(config.id());
        Layout base = before == null || before.layout() == null ? ownLayout.get() : before.layout();
        Layout layout = config.tabs().isEmpty() ? null : ServerTabs.merge(base, config.tabs(), keepChanges);
        Map<String, String> changes = before == null || !keepChanges ? Map.of() : before.changes();

        boolean showLogo = allowedLogo != null && allowedLogo.equals(config.theme().logo());
        ServerProfile profile = new ServerProfile(
                config, true, autoUpdate, config.revision(), changes, layout, showLogo
        );
        store(profile);
        activate(profile);
    }

    private void activate(@Nullable ServerProfile profile) {
        ServerProfile accepted = profile != null && profile.accepted() ? profile : null;
        if (accepted == null && active == null || accepted != null && accepted.equals(active)) return;

        active = accepted;
        listener.use(accepted);
    }

    private void replace(ServerProfile profile) {
        active = profile;
        store(profile);
    }

    private void store(ServerProfile profile) {
        save(known().with(profile));
    }

    private void save(KnownServer server) {
        // Most of the time the server only repeats what is known
        if (server.equals(servers.put(address, server))) return;

        listener.save(servers);
    }

    private KnownServer known() {
        return servers.getOrDefault(address, new KnownServer(null, Map.of()));
    }

    public interface Listener {

        /** @param profile null to go back to what belongs to the player */
        void use(@Nullable ServerProfile profile);

        void save(@NotNull Map<String, KnownServer> servers);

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
