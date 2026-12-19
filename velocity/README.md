# velocity

Plugin for a Velocity proxy. The whole network is one server for the mod. How to use it is described in
[docs/server.md](../docs/server.md).

Only contains what needs Velocity: events, command and `AdvancedChatProxy` for other plugins. The rest is in
[`server`](../server), which it ships together with [`api`](../api) and [`core`](../core).

- Nothing is sent while a player changes the server, since the game is not ready then. Changes follow on arrival.
- Velocity has no main thread, events come from several ones.
