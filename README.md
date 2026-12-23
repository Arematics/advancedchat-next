<p align="center">
  <img src="docs/images/banner.png" alt="AdvancedChat Next" width="100%">
</p>

<p align="center">
  <b>A new chat for Minecraft 26.3 and 26.4 on Fabric.</b> Several chat windows at once, tabs, filters that fill them,<br>
  and plugins for Paper and Velocity that let servers suggest a matching setup in their own look.
</p>

<p align="center">
  <a href="#try-it-out">Try it out</a> ·
  <a href="#what-it-can-do">Features</a> ·
  <a href="docs/server.md">For servers</a> ·
  <a href="docs/architecture.md">Architecture</a> ·
  <a href="CONTRIBUTING.md">Contribute</a>
</p>

![Three chat windows with tabs, unread counters and colored messages](docs/images/windows.webp)

> [!NOTE]
> **This project is AI-managed.** Code, tests, texts and the logo are made and maintained by AI (Claude) under human
> direction. Please keep that in mind when you use it, review it or contribute.
>
> **Status:** beta, not final yet. Files and the API can still change.

## What it can do

### Windows and tabs

- **See several tabs at once.** Drag a tab out of the bar, or right click it and choose *Move to own window*.
- Plus opens a new tab or window. A right click on a tab edits, moves or pins it. Pinned tabs stay in front and
  cannot be moved or deleted by accident.
- The menu <kbd>⋮</kbd> locks the window or puts it back to where the game shows its chat.
- A tab shows everything, only players, only the server, messages with a text or pattern, or **what your filters find**.
- A counter shows what you have missed. <kbd>↓</kbd> leads back to the newest message.

### Filters

| | |
|---|---|
| ![A filter with its settings and a preview](docs/images/filter-editor.webp) | ![A tab that shows what a filter finds](docs/images/tab-editor.webp) |

- Color, highlight, replace or hide messages. Get a toast, a sound or have them read aloud.
- **Give a filter its own tab with one click**, even if it changes nothing.
- Right click a message and choose *Create filter* to start with its text.
- Try everything out on real messages before you save. Share a filter through the clipboard.

You find them in the settings below *Filters*.

### Everything else

| | |
|---|---|
| ![The menu of a message](docs/images/message-menu.webp) | ![Suggestions while typing](docs/images/typing.webp) |

- 5000 messages of history, a view that stays where you read, time, player heads and stacked repetitions.
- While typing: `:heart:` becomes ❤, `3*64=` offers the result, `@` offers players.
- Right click a message to copy it, reply to its player or remove it for yourself.
- Settings with search, preview and undo. English and German.

### Hotkeys

| Key | While the chat is closed |
|---|---|
| <kbd>↑</kbd> | Open the chat with your last message |
| <kbd>←</kbd> <kbd>→</kbd> | Previous or next tab |
| <kbd>↓</kbd> | Next **unread** tab |
| not assigned | Open the chat and **keep moving**, keep it visible, switch to your next favorite profile, open the settings |

Change them in the controls of the game. <kbd>F1</kbd> hides the chat together with the HUD. The settings also open with the
logo in the menu behind <kbd>Esc</kbd>.

### Setups from servers

| | |
|---|---|
| ![A server suggests a setup](docs/images/server-setup.webp) | ![The chat in the look of the server](docs/images/server-look.webp) |

A server can suggest tabs, filters, settings and its own colors, with a different setup for every group of players. You see
what it contains before you accept it. Updates arrive automatically or after asking you.

An accepted setup is a **profile** with its own settings, filters, tabs and windows. You can create more of them,
duplicate them and choose the servers each one is used on.

## Try it out

Download the newest version from the [releases](https://github.com/Arematics/advancedchat-next/releases). `mc26.4` in the name
is the Minecraft version it is made for:

| File | Goes into |
|---|---|
| `advancedchat-next-fabric-mc26.4-<version>.jar` | `mods` of the game, with Fabric Loader and [Fabric API](https://modrinth.com/mod/fabric-api) |
| `advancedchat-next-velocity-<version>.jar` | `plugins` of the proxy, for a network with any of these Minecraft versions |
| `advancedchat-next-paper-mc26.4-<version>.jar` | `plugins` of the server, only without a proxy |

Players only need the mod. How to set up the plugins is described in [docs/server.md](docs/server.md).

### Build it yourself

You need [JDK 25](https://adoptium.net). This starts the game with the mod:

```bash
./gradlew :app-fabric-26.4:runClient
```

`./gradlew build` creates the files of a release: in `versions/<version>/app-fabric/build/libs`,
`versions/<version>/paper/build/libs` and `velocity/build/libs`.

## Supported Minecraft versions

> [!IMPORTANT]
> AdvancedChat Next is in **beta** and not final yet. Expect bugs, and that files and the API still change.

Every Minecraft version is supported until **six months after its release**, the newest one we have at least until the next
one is ready. Minecraft has four larger versions a year, so there are two or three at the same time.

| Minecraft | Released | Supported until | Java |
|---|---|---|---|
| 26.4 | December 2026 | June 2027 | 25 |
| 26.3 | September 2026 | March 2027 | 25 |

- Supported means: every release contains a mod and a Paper plugin for each of these versions, with the same features and
  fixes. There is one Velocity plugin for all of them.
- Small updates such as 26.4.1 belong to their version, the files for 26.4 are for all of them. Only the latest one is
  tested.
- A new Minecraft version follows as soon as Fabric API exists for it.
- Afterwards the version gets no updates any more. Its last file stays available.

## Modules

Minecraft changes with every version. Only the adapters know it, everything else is plain Java.

| Module | Content | Knows |
|---|---|---|
| [`api`](api) | Text, messages, description of screens, ports, API for extensions | nothing |
| [`core`](core) | History, windows, tabs, filters, settings, server setups | `api` |
| [`ui`](ui) | Our own toolkit for screens: layout, scrolling, focus and all controls | `api` |
| [`platform-mc`](platform-mc) | Adapter for Minecraft | Minecraft |
| [`versions`](versions) | What differs between the Minecraft versions, a small folder for each | Minecraft |
| [`app-fabric`](app-fabric) | Connects everything to the mod, tests in the real game | everything |
| [`server`](server) | What the plugins share: files, who gets what, commands | `core` |
| [`paper`](paper) | Plugin for a server without a proxy | Paper |
| [`velocity`](velocity) | Plugin for a network | Velocity |

## Project

- [CONTRIBUTING.md](CONTRIBUTING.md): building, testing and how issues are handled
- [docs/architecture.md](docs/architecture.md): how it works and why
- [docs/compatibility.md](docs/compatibility.md): how different versions of the mod and the plugins work together
- [docs/releasing.md](docs/releasing.md): how a version is released
- [CHANGELOG.md](CHANGELOG.md): what has changed

A chat log and macros are not planned for the first version.

## Credits and license

[MIT](LICENSE). The feature set is inspired by DarkKronicle's AdvancedChat mods and their community continuation. This is
an independent implementation, it contains no code from them and is not affiliated with them.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
