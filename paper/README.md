# paper

Plugin for Paper 26.3. It chooses a chat setup for every player with the mod and sends it. Players without the mod do not
notice anything. How to use it is described in [docs/server.md](../docs/server.md).

- `ChatServer`: knows which players have the mod and sends them their setup
- `SetupFiles`: reads `config.yml` and `configs/*.yml`. With a mistake in a file nothing changes.
- `AdvancedChatService`: for other plugins, for example to choose the setup by rank
- `ServerCommand`: `/acs reload|refresh|status`

It ships [`api`](../api) and [`core`](../core), so a setup is checked by the same rules as in the mod.

```bash
./gradlew :paper:test
```

Try it with `EULA=true scripts/server.sh`, see the [README](../README.md#try-it-out).
