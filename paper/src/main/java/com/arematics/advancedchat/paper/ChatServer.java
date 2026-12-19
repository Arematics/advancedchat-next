package com.arematics.advancedchat.paper;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import com.arematics.advancedchat.core.server.ServerLink;
import com.google.gson.JsonObject;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Tells the mods of the players which configuration they get. */
class ChatServer implements AdvancedChatService, Listener {

    private static final JsonObject NO_CONFIG = new JsonObject();

    static {
        NO_CONFIG.addProperty("type", "no_config");
    }

    private final Plugin plugin;
    private final Map<UUID, Connection> connections = new HashMap<>();
    private ServerSetup setup = ServerSetup.EMPTY;
    private @Nullable ConfigChooser chooser;

    ChatServer(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    /** Players whose configuration has changed get the new version. */
    void setSetup(@NotNull ServerSetup setup) {
        this.setup = setup;
        refreshAll();
    }

    @NotNull ServerSetup setup() {
        return setup;
    }

    /** @return id of the configuration the player was offered, or null for none */
    @Nullable String configOf(@NotNull Player player) {
        Connection connection = connections.get(player.getUniqueId());
        JsonObject config = connection == null ? null : connection.config();
        return config == null ? null : config.get("id").getAsString();
    }

    /** The mod tells which channels it knows when the player joins. */
    @EventHandler
    public void onChannel(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(ServerLink.CHANNEL)) connect(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        connections.remove(event.getPlayer().getUniqueId());
    }

    /** Also for players who are online already when the plugin starts. */
    void connect(@NotNull Player player) {
        boolean known = connections.putIfAbsent(player.getUniqueId(), new Connection()) != null;
        if (!known) refresh(player);
    }

    @Override
    public boolean hasMod(@NotNull Player player) {
        return connections.containsKey(player.getUniqueId());
    }

    @Override
    public void setChooser(@Nullable ConfigChooser chooser) {
        this.chooser = chooser;
        refreshAll();
    }

    @Override
    public void refresh(@NotNull Player player) {
        Connection connection = connections.get(player.getUniqueId());
        if (connection == null) return;

        JsonObject config = choose(player);
        if (!connection.setConfig(config)) return;

        send(player, config == null ? NO_CONFIG : config);
    }

    private void refreshAll() {
        plugin.getServer().getOnlinePlayers().forEach(this::refresh);
    }

    private @Nullable JsonObject choose(Player player) {
        String id = chooser == null ? setup.choose(player::hasPermission) : chooser.choose(player);
        return id == null ? null : setup.configs().get(id);
    }

    private void send(Player player, JsonObject message) {
        byte[] bytes = message.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > ServerLink.MAX_LENGTH) {
            plugin.getLogger().warning("Setup is too large: " + bytes.length + " bytes");
            return;
        }
        player.sendPluginMessage(plugin, ServerLink.CHANNEL, bytes);
    }

}
