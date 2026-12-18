# advancedchat-next

Working title. A new chat mod for Minecraft (Fabric, first target 26.3) with chat windows, tabs, filters, macros, a chat
log and server-provided views.

> **AI-managed project.** The code, tests and documentation of this project are written and maintained by AI (Claude)
> under human direction. Please keep that in mind when you review, use or contribute to it.

**Status:** early foundation. There is no playable mod yet.

## Modules

| Module | Content | May use Minecraft or owo-lib |
|---|---|---|
| `api` | Text and message model, UI description, ports, extension API | no |
| `core` | Message processing and history | no |

Adapters for Minecraft and owo-lib follow in modules of their own. See [docs/architecture.md](docs/architecture.md).

## Build

Requires JDK 25.

```bash
./gradlew build
```

## Credits and license

Licensed under [MIT](LICENSE). The feature set is inspired by DarkKronicle's AdvancedChat mods and their community
continuation. This is an independent implementation, it contains no code from them and is not affiliated with them.
