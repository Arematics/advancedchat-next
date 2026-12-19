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
| `EULA=true scripts/paper-test.sh <folder with Paper.jar>` | Together with a real Paper server |
| `scripts/pictures.sh` | Takes the pictures of the README again |

Screenshots of every step are in `build/run/<test>-<backend>/screenshots`.

- Wait for what should happen (`context.waitFor`), not for a fixed time.
- One check class per topic. It leaves the chat as it was.
