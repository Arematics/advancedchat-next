# Different versions together

Players update at once, servers months later, and sometimes the other way round. Nothing may break then: no setup, no
profile, no setting.

| Case | What happens |
|---|---|
| The server is older | What it does not send gets a default. Everything it sends means the same as before. |
| The server is newer | A tab, filter, window, color or setting the mod does not know is left out, the rest works. After an update of the mod the missing parts arrive, also if the server has changed nothing. |
| Files are from an older version | Everything is kept, new values get a default |
| Files are from a newer version | A profile that cannot be read is left out, the others stay. The whole file is kept as `profiles.json.broken`. |
| A shared profile is from another version | Settings, tabs and filters the mod does not know are left out, the rest is loaded. |

Mods up to 0.2.0-beta.1 refuse the whole setup of a newer server instead, and lose all profiles except the standard one if a
single one cannot be read.

## Rules

1. Only add. Never rename, remove or reuse a setting, a value of a choice or a field, neither in a setup nor in a file.
2. A new field has a default that does exactly what happened without it.
3. Older mods ignore unknown fields. If ignoring a field would do harm, such as a filter that then hides too much, it needs a
   new value of `match` or `replacement` instead. Then older mods leave out the whole tab or filter.
4. Never lower a limit. Raising the number of tabs, windows or filters makes older mods refuse the whole setup.
5. If this is not possible, the change needs a new channel `advancedchat:v2`. The plugins then also keep serving
   `advancedchat:v1` in its old form, as long as mods that only know this one are supported.

## How it is tested

`core/src/test/resources/compat/<version>` has the examples of every released version, written by its own code:

| File | Content |
|---|---|
| `setup.json` | A setup with everything a server could send |
| `understood.json` | What the mod made of it |
| `profiles/` | All files of the profiles |
| `settings.json` | Every setting with its valid values |

`CompatibilityTest` reads them with every build. New values may appear, but every old one has to be there unchanged. If it
fails, fix the change. **Never change the examples of a released version**, they are what players and servers really have.

A new setting, tab rule or filter action becomes part of the examples by itself. Add a new field to `Examples`.

`scripts/compat-examples.sh` writes the examples of the next version, and a release without them stops.

The other way round, the newest released mod plays on real servers with the new plugins before every release, see
[app-fabric](../app-fabric/README.md#with-real-servers). It has to accept a setup with everything the new version knows, and
to understand at least what its own plugin could send.
