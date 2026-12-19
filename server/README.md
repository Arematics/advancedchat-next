# server

What the plugins for [Paper](../paper) and [Velocity](../velocity) share. Plain Java without Bukkit or Velocity.

- `ChatServer`: knows which players have the mod and sends them their setup
- `SetupFiles`: reads `config.yml` and `configs/*.yml`. With a mistake in a file nothing changes.
- `ServerCommand`: `/acs reload|refresh|status`
- `Players`: what a plugin has to provide

The examples for the first start are in `src/main/resources/advancedchat-examples`.

```bash
./gradlew :server:test
```
