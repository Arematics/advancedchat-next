# For servers

The plugin `paper` lets a server suggest chat setups to players with the mod, in its own look. Players without the mod do
not notice anything. It needs Paper 26.3.

```bash
./gradlew :paper:jar
```

The plugin is `paper/build/libs/advancedchat-next-paper-<version>.jar`. The first start creates examples in
`plugins/AdvancedChatNext`.

## Setups

Every file in `configs` is one setup with settings, tabs, filters and a look. `config.yml` decides who gets which one: the
first in the list the player has the permission for. A plugin can decide instead, see below.

Servers behind one proxy have the same address for the player. Give them the same files, or different names for different
setups, otherwise every change of the server looks like an update.

What the player sees:

1. On the first join a screen shows what the setup contains. Nothing is used before the player agrees.
2. "Update automatically" is on at first. A new version then arrives without a question and replaces own changes to the
   setup. Without it the player is told and decides, also whether own changes are kept.
3. The setup only counts on this server. Own settings, tabs and filters come back after leaving.
4. The decision is kept for every setup, so somebody who joins the team is asked about the team setup.
5. "Server" in the chat settings shows the setup at any time, to update it, to stop using it or to accept it later.

| Command | Effect |
|---|---|
| `/acs reload` | Reads the files. Players with a changed setup get the new version. With a mistake in a file nothing changes. |
| `/acs refresh [player]` | Chooses the setup again, for example after the permissions have changed. The console has to name the player. |
| `/acs status` | Shows the setups and the players with the mod. |

They need the permission `advancedchat.admin`. Settings are named as in the `settings.json` of the mod, filters and tabs as
in the examples. What a version of the mod does not know is left out.

### Tabs

`match` decides what a tab shows: `all`, `players`, `server`, `contains` and `regex` (with `text`), or `filter` with the
names of filters of the same setup, for example `filters: ["Reports"]`.

The texts of a filter can have up to 1000 characters.

Symbols of a resource pack (`<sprite:items:item/gui/friend>`) can be found by their names in tabs and filters, as
`:item/gui/friend:`. Names outside of `minecraft` keep their namespace: `:example:rank/vip:`.
Players see the symbol itself in the editors, the setup always contains the name.

## Look

With the setup the chat and its settings take over the look of the server: the tab bars, the message menu and all screens of
the mod. `theme` in `config.yml` is for everybody, a setup can change parts of it.

| Value | Effect |
|---|---|
| `accent` | Buttons, switches and the active tab |
| `background` | Background of screens, all other shades follow from it |
| `border` | Around screens, menus and open chat windows |
| `logo` | PNG next to the title of screens and in the tab bars, hidden until the player allows it |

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
    compileOnly("com.arematics.advancedchat:advancedchat-next-paper:<version>")
}
```

Write `softdepend: [AdvancedChatNext]` into your `plugin.yml`, so the service exists when your plugin starts.

```java
AdvancedChatService chat = getServer().getServicesManager().load(AdvancedChatService.class);

chat.setChooser(player -> isInTeam(player) ? "team" : "player");

// After something has changed that the choice depends on
chat.refresh(player);
```

## Protocol

JSON as UTF-8 on the channel `advancedchat:v1`. An incompatible change gets a new channel, unknown types are ignored.

| To the mod | Content |
|---|---|
| `config` | `id`, `revision`, `name`, `description`, `settings`, `tabs`, `filters`, `theme` |
| `no_config` | There is nothing for this player |

The mod sends nothing back. `theme` contains `accent`, `background`, `border` and `logo` (PNG as Base64).
