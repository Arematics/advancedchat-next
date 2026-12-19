# api

The language all other modules speak. Plain Java, without Minecraft, Fabric or owo-lib.

| Package | Content |
|---|---|
| `text`, `message` | `ChatText` and `ChatMessage`. Both never change, every change returns a new one. |
| `ui` | `UiNode` describes a screen, `UiScreens` opens it, `UiTheme` gives it colors. |
| `platform` | Ports: what the mod needs from the game, for example `Canvas`, `ClientActions`, `Notifier`. |
| `config`, `input` | Settings and suggestions for the chat input. |
| `extension` | What other mods can add: `MessageProcessor` and `SuggestionSource`. |

## Rules

- No type of Minecraft or owo-lib may appear here. They are not on the classpath, so it would not compile.
- Data only the game understands travels as `NativeHandle`.
- A port covers what the mod needs today. Add a method once something uses it.

```bash
./gradlew :api:test
```
