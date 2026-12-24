# paper

Plugin for a Paper server without a proxy, built once for every Minecraft version. With a proxy use [`velocity`](../velocity). How to use it is described in
[docs/server.md](../docs/server.md).

Only contains what needs Bukkit: events, command and `AdvancedChatService` for other plugins. The rest is in
[`server`](../server), which it ships together with [`api`](../api) and [`core`](../core).
