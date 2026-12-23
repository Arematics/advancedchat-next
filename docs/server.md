# For servers

A plugin lets a server suggest chat setups to players with the mod, in its own look. Players without the mod do not notice
anything. There is one for a proxy and one for a server without a proxy:

| You have | Install | Files are in |
|---|---|---|
| A network with Velocity | `advancedchat-next-velocity-<version>.jar`, only on the proxy. Minecraft 26.4 needs a Velocity that knows it, for example 4.4.1 | `plugins/advancedchat-next` |
| One server without a proxy | `advancedchat-next-paper-mc26.4-<version>.jar`, the one for your Minecraft version | `plugins/AdvancedChatNext` |

```bash
./gradlew :velocity:jar :paper-26.4:jar
```

They are in `velocity/build/libs` and `versions/26.4/paper/build/libs` and need Java 25. The first start creates examples. The files are the same for both.

**A network is one server for the mod.** Players are asked once, use one profile everywhere and notice nothing when they
change the server. If a server behind the proxy has the plugin as well, it is ignored and the proxy writes a warning.

## Setups

Every file in `configs` is one setup with settings, tabs, filters and a look. `config.yml` decides who gets which one: the
first in the list the player has the permission for. A plugin can decide instead, see below.

What the player sees:

1. On the first join the chat shows the setup with example messages, and a panel beside it asks. Nothing is used before the
   player agrees.
2. "Auto update" is on at first. A new version then arrives without a question and replaces own changes to the
   setup. Without it the player is told and decides, also whether own changes are kept.
3. The setup becomes a profile of the player with its name, and is used on this server from then on. It has its own settings,
   filters, tabs and windows, so nothing the player has elsewhere is changed or shown in it.
4. The decision is kept for every setup, so somebody who joins the team is asked about the team setup.
5. "Profile" in the chat settings shows the setup at any time, to update it or to accept it later. The player can change the
   profile, reset it to exactly what the setup contains, delete it, duplicate it into
   one of their own without updates, or use another one on this server.

| Command | Effect |
|---|---|
| `/acs reload` | Reads the files. Players with a changed setup get the new version. With a mistake in a file nothing changes. |
| `/acs refresh [player]` | Chooses the setup again, for example after the permissions have changed. The console has to name the player. |
| `/acs status` | Shows the setups and the players with the mod. |

They need the permission `advancedchat.admin`, on a network from a permission plugin on the proxy. Settings are named as in the `settings.json` of the mod, filters and tabs as
in the examples. What a version of the mod does not know is left out.

### Tabs

`match` decides what a tab shows: `all`, `players`, `server`, `contains` and `regex` (with `text`), or `filter` with the
names of filters of the same setup, for example `filters: ["Reports"]`.

### Windows

`windows` puts tabs into windows of their own, next to the first window. All other tabs go into the first one.

```yaml
windows:
  - width: 48          # no tabs: size and place of the first window
    height: 45
  - tabs: [team, reports]
    x: 100             # 0 is the left edge, 100 the right one
    y: 100             # 0 is the upper edge, 100 right above the hotbar
    width: 38          # percent of the screen, so it fits every size of the game
    height: 30
```

A setup can have five windows, and a tab can be in one of them. Without `x` and `y` a window is in the lower right corner,
the first one in the lower left. Players can move everything. A window moves back when an update changes its place and the
player does not keep the own changes.

With `exclusive: true` the messages of a tab only appear there. That is useful for a second window, so nothing is shown
twice. If several exclusive tabs match a message, only the first one gets it, in the order of the windows and their tabs. Up
to version 0.2.1-beta.1 all of them got it, so better use patterns that do not overlap.

The texts of a filter can have up to 1000 characters.

Symbols of a resource pack (`<sprite:items:item/gui/friend>`) can be found by their names in tabs and filters, as
`:item/gui/friend:`. Names outside of `minecraft` keep their namespace: `:example:rank/vip:`.
Players see the symbol itself in the editors, the setup always contains the name.

### Preview

Before players accept a setup, their chat already looks like it, frozen and with some made-up messages. Tabs and filters that look for a
plain text get a fitting one. With `examples` you write them yourself, which is useful for patterns and for the real format of
your chat:

```yaml
examples:
  - "&c[Team] &bAnna&7: Can somebody look at the market?"
  - "&8[&aShop&8] &fYou have sold 64 bread"
```

Up to 20 messages with 256 characters each. Color codes (`&c`, `&#FFAA00`) and names of symbols (`:item/gui/friend:`) work.
Nothing of it ever reaches the real chat. Versions of the mod up to 0.2.1-beta.1 ignore it.

## Look

With the setup the chat and its settings take over the look of the server: the tab bars, the message menu and all screens of
the mod. `theme` in `config.yml` is for everybody, a setup can change parts of it.

| Value | Effect |
|---|---|
| `accent` | Buttons, switches and the active tab |
| `background` | Background of screens, all other shades follow from it |
| `border` | Around screens, menus and open chat windows |
| `logo` | PNG next to the title of the settings and other screens, hidden until the player allows it |

The logo is a file next to `config.yml`, the plugin sends it to the players. The mod never loads pictures from the internet,
so a URL does not work. Accepting a setup does not show the logo: players turn it on themselves, and a new logo needs a new
yes. Only PNG files with at most 512x512 pixels and 100 KB are accepted.

Colors are adjusted if text would not be readable on them. Players can turn the look off without giving up the setup.

## For other plugins

Add the plugin from the releases on GitHub. Do not put it into your own jar, it runs as a plugin on the server.

```kotlin
repositories {
    ivy("https://github.com/Arematics/advancedchat-next/releases/download/") {
        patternLayout { artifact("v[revision]/[artifact]-[revision].jar") }
        metadataSources { artifact() }
        content { includeGroup("com.arematics.advancedchat") }
    }
}

dependencies {
    // or advancedchat-next-velocity
    compileOnly("com.arematics.advancedchat:advancedchat-next-paper:<version>")
}
```

### Paper

Write `softdepend: [AdvancedChatNext]` into your `plugin.yml`, so the service exists when your plugin starts.

```java
AdvancedChatService chat = getServer().getServicesManager().load(AdvancedChatService.class);

chat.setChooser(player -> isInTeam(player) ? "team" : "player");

// After something has changed that the choice depends on
chat.refresh(player);
```

### Velocity

Add `@Dependency(id = "advancedchat-next", optional = true)` to your plugin. The chooser can be called on any thread.

```java
AdvancedChatProxy chat = proxy.getPluginManager().getPlugin("advancedchat-next")
        .flatMap(PluginContainer::getInstance)
        .map(AdvancedChatProxy.class::cast)
        .orElseThrow();

chat.setChooser(player -> isInTeam(player) ? "team" : "player");
chat.refresh(player);
```

## Protocol

JSON as UTF-8 on the channel `advancedchat:v1`. An incompatible change gets a new channel, unknown types are ignored.
The plugin and the mods can have different versions, see [compatibility](compatibility.md).

| To the mod | Content |
|---|---|
| `config` | `id`, `revision`, `name`, `description`, `settings`, `tabs`, `windows`, `filters`, `examples`, `theme` |
| `no_config` | There is nothing for this player |

The mod sends nothing back. `theme` contains `accent`, `background`, `border` and `logo` (PNG as Base64).
