# core

Everything the mod decides. Plain Java that only knows [`api`](../api), so all of it is tested without starting the game.

| Package | Content | Good place to start |
|---|---|---|
| (root) | History, pipeline, wrapped lines, recognizing players | `MessageHistory`, `ChatWindow` |
| `layout` | Windows, tabs and their menus | `ChatLayout`, `Layout`, `TabBar` |
| `filter` | Filters, their screens and how tabs use them | `Filters`, `CompiledFilter`, `FilterEditor` |
| `config` | Settings with layers and their screen | `Settings`, `Layer` |
| `input` | Shortcodes, calculator, mentions | `InputAssistant` |
| `menu` | What can be done with one message | `MessageActions` |
| `profile` | Profiles and which one is used | `Profiles`, `ProfilePage`, `ProfileFiles` |
| `server` | Setups suggested by servers | `ServerLink`, `ServerConfig`, `ConfigReader` |

A message travels from `MessageIntake` through `MessagePipeline` (sender, filters) into `MessageHistory`. Every tab listens
to the history and shows what its `TabFilter` accepts.

## Rules

- Everything runs on the main thread of the game. Nothing here may block it.
- Patterns come from players and servers. Use `PatternSearch`, it stops patterns that take too long.
- Files can be edited by hand or come from an older version. Reading them must repair or refuse, never fail later.
- Texts live in the language files of [`app-fabric`](../app-fabric), always in English and German.

```bash
./gradlew :core:test
```
