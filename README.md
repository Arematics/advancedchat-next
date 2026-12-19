# advancedchat-next

Working title. A new chat mod for Minecraft (Fabric, first target 26.3) with chat windows, tabs, filters, macros, a chat
log and setups suggested by servers.

> **AI-managed project.** The code, tests and documentation of this project are written and maintained by AI (Claude)
> under human direction. Please keep that in mind when you review, use or contribute to it.

**Status:** early foundation. The mod replaces the chat display: 5000 messages of history, a stable view while
scrolled up, a counter for new messages and one for the input length. Time, colors, stacking and history size can be changed
on a settings screen with search, preview and undo. It opens from the chat options of the game or with a key of your
choice.

While the chat is open, every window has a tab bar:

- Plus creates a tab, a right click edits one: which messages it shows, a start text such as `/msg Alex `, text size.
- Drag a tab out to give it an own window, or onto another tab bar to move it there.
- Drag the free part of the bar to move a window, its right end to resize it.

Players are recognized even on servers with an own chat format, so their heads, replying and filtering by player work
there too.

Filters change new messages and tell you about them. They are opened from the settings screen:

- Find text, a pattern or every message, if you like only from one player or on one server.
- Replace, color, highlight or hide it, show it as a toast or above the hotbar, play a sound or read it aloud.
- Sub-filters work only on the found text. A filter can be copied to the clipboard and pasted by others.
- Every screen has an input to try filters out.

The chat input helps while typing, using the suggestion list of the game:

- `:heart:` becomes ❤. A colon and the tab key list all shortcodes, own ones can be added in the settings.
- `3*64=` offers the result, `[3*64]` is replaced by it.
- `@` offers players. Color codes such as `&a` can be shown in their color.

A right click on a message opens a menu: copy it, reply to its player, create a filter from it or remove it for yourself.

Servers can suggest a chat setup, a different one for every group of players. You see what it contains before you accept it,
it only counts on that server, and updates arrive automatically or after asking you. The chat and its
settings can take over the colors and the logo of the server. It needs the plugin, see [docs/server.md](docs/server.md).

There are no macros, chat log or themes yet.

## Modules

| Module | Content | May use Minecraft or owo-lib |
|---|---|---|
| `api` | Text and message model, UI description, ports, extension API | no |
| `core` | Message processing, history, windows, tabs, filters and settings | no |
| `platform-mc-26.3` | Adapter for Minecraft 26.3: text, messages, actions, drawing | Minecraft |
| `ui-owo` | Adapter for owo-lib: turns `UiNode` trees into screens | both |
| `app-fabric` | Entry point that connects everything, adapter tests | both |
| `paper` | Plugin for servers: chooses the setup of a player, service for other plugins | no, only Paper |

See [docs/architecture.md](docs/architecture.md).

## Build

Requires JDK 25. There is no official owo-lib for Minecraft 26.3 yet, so a pinned community port is built once:

```bash
scripts/install-owo.sh
```

```bash
./gradlew build
```

The mod ends up in `app-fabric/build/libs` and contains owo-lib. It needs Fabric API.

## Adapter tests

They run in the real Minecraft client, without a visible window, sound or access to the clipboard. Both commands accept `-Pbackend=opengl` (default) or `-Pbackend=vulkan`.

```bash
./gradlew :app-fabric:runClientGameTest
```

The same tests against the jar players install:

```bash
./gradlew :app-fabric:runReleaseJarTest
```

`-Ponly=filters,input` runs only some parts of `runClientGameTest` while working on them.

With a real Paper server. The folder has to contain `Paper.jar` and is only read:

```bash
EULA=true scripts/paper-test.sh <folder>
```

## Credits and license

Licensed under [MIT](LICENSE). The feature set is inspired by DarkKronicle's AdvancedChat mods and their community
continuation. This is an independent implementation, it contains no code from them and is not affiliated with them.
