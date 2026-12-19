<p align="center">
  <img src="docs/branding/banner.png" alt="AdvancedChat Next" width="100%">
</p>

<p align="center">
  <b>A new chat for Minecraft 26.3 on Fabric.</b> Several chat windows at once, tabs, filters that fill them,<br>
  and a Paper plugin that lets servers suggest a matching setup in their own look.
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
> **Status:** working title and not released yet. Names, files and the API can still change.

## What it can do

### Windows and tabs

- **See several tabs at once.** Drag a tab out of the bar, or choose *Move to own window* in the menu <kbd>⋮</kbd>.
- Plus opens a new tab or window. A right click on a tab edits, moves or locks it.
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

You find them in the chat below <kbd>⋮</kbd> → *Filters*.

### Everything else

| | |
|---|---|
| ![The menu of a message](docs/images/message-menu.webp) | ![Suggestions while typing](docs/images/typing.webp) |

- 5000 messages of history, a view that stays where you read, time, player heads and stacked repetitions.
- While typing: `:heart:` becomes ❤, `3*64=` offers the result, `@` offers players.
- Right click a message to copy it, reply to its player or remove it for yourself.
- Settings with search, preview and undo. English and German.

### Setups from servers

| | |
|---|---|
| ![A server suggests a setup](docs/images/server-setup.webp) | ![The chat in the look of the server](docs/images/server-look.webp) |

A server can suggest tabs, filters, settings and its own colors, with a different setup for every group of players. You see
what it contains before you accept it, and it only counts on that server. Updates arrive automatically or after asking you.

## Try it out

You need [JDK 25](https://adoptium.net) and `git`. The scripts are for macOS and Linux; on Windows use them in WSL or Git
Bash.

**The mod alone.** Builds everything and starts the game. The first start takes a few minutes.

```bash
scripts/client.sh
```

**With a server.** Start a Paper server with the plugin in one terminal. It downloads Paper once, only this computer can
join, and you have to agree to the [Minecraft EULA](https://aka.ms/MinecraftEULA):

```bash
EULA=true scripts/server.sh
```

As soon as it says `Done`, start the game in another terminal:

```bash
scripts/client.sh localhost
```

The server suggests the *Recommended chat setup*. To see that the team gets another one, type this into the terminal of
the server:

```text
op Dev
acs refresh Dev
```

The setups are in `run/server/plugins/AdvancedChatNext`. Change something, for example a color in `config.yml`, and type
`acs reload`: once you use the setup, your chat changes right away. More in [docs/server.md](docs/server.md).

**In your own game.** Build it, then put `app-fabric/build/libs/advancedchat-next-<version>.jar` into the `mods` folder of
an installation with Fabric Loader and [Fabric API](https://modrinth.com/mod/fabric-api). owo-lib is included. The plugin
for your server is `paper/build/libs/advancedchat-next-paper-<version>.jar`.

```bash
scripts/install-owo.sh && ./gradlew build
```

## Supported Minecraft versions

Every Minecraft version is supported until **six months after its release**, the newest one we have at least until the next
one is ready. Minecraft has four larger versions a year, so there are two or three at the same time.

| Minecraft | Released | Supported until | Java |
|---|---|---|---|
| 26.3 | September 2026 | March 2027 | 25 |

- Supported means: every release contains a file for each of these versions, with the same features and fixes.
- Small updates such as 26.3.1 belong to their version. Only the latest one is tested.
- A new Minecraft version follows as soon as Fabric API and owo-lib exist for it.
- Afterwards the version gets no updates any more. Its last file stays available.

## Modules

Minecraft and its libraries change with every version. Only the adapters know them, everything else is plain Java.

| Module | Content | Knows |
|---|---|---|
| [`api`](api) | Text, messages, description of screens, ports, API for extensions | nothing |
| [`core`](core) | History, windows, tabs, filters, settings, server setups | `api` |
| [`platform-mc-26.3`](platform-mc-26.3) | Adapter for Minecraft 26.3 | Minecraft |
| [`ui-owo`](ui-owo) | Adapter that turns described screens into real ones | Minecraft, owo-lib |
| [`app-fabric`](app-fabric) | Connects everything to the mod, tests in the real game | everything |
| [`paper`](paper) | Plugin for servers | Paper |

## Project

- [CONTRIBUTING.md](CONTRIBUTING.md): building, testing and how issues are handled
- [docs/architecture.md](docs/architecture.md): how it works and why
- [docs/releasing.md](docs/releasing.md): how a version is released
- [CHANGELOG.md](CHANGELOG.md): what has changed

A chat log and macros are not planned for the first version.

## Credits and license

[MIT](LICENSE). The feature set is inspired by DarkKronicle's AdvancedChat mods and their community continuation. This is
an independent implementation, it contains no code from them and is not affiliated with them.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
