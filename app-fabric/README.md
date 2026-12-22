# app-fabric

The mod itself. `AdvancedChat` creates everything and connects it, `AdvancedChatClient` is the entry point. The jar contains
all other modules and owo-lib.

Texts are in `src/main/resources/assets/advancedchat-next/lang`, the files of a player in `config/advancedchat-next`.

## Tests in the real game

They use the real mouse and keyboard input of the game, without a visible window, sound or access to the clipboard.

| Command | What it runs |
|---|---|
| `./gradlew :app-fabric:runClientGameTest` | All checks |
| `… -Ponly=layout,filters` | Some parts, the names are in `AdapterTest` |
| `… -Pbackend=vulkan` | With Vulkan instead of OpenGL |
| `./gradlew :app-fabric:runReleaseJarTest` | The same with the jar players install |
| `… -Pmods=<folder>` | The release jar together with other mods |
| `… -Pmods=old` | The release jar together with the old AdvancedChat |

### With real servers

Starts a Paper server, then two of them behind a Velocity proxy, with the plugins of this version. The mod joins, accepts
setups, gets updates and changes the server. This runs on GitHub with every pull request and before every release.

```bash
scripts/servers.sh
```

```bash
./gradlew :app-fabric:runServersTest -Peula=true
```

`-Peula=true` means that you agree to the [EULA of Minecraft](https://aka.ms/MinecraftEULA). With
`-Pclient=<folder>/advancedchat-next-<version>.jar` a released mod plays instead of the one built here, as GitHub does with
the newest release. That is why `RealServersTest` only uses the screens and files of the mod and none of its classes.

### Rules

Screenshots of every step are in `build/run/<test>-<backend>/screenshots`.

- Wait for what should happen (`context.waitFor`), not for a fixed time.
- One check class per topic. It leaves the chat as it was.
