# platform-mc-26.3

Adapter for Minecraft 26.3. A new Minecraft version gets a new module like this one, the logic stays.

- `TextConverter`, `MessageReader`: text and messages of the game ↔ those of [`api`](../api)
- `ChatOverlay`: shows the chat in place of the one of the game and passes on the mouse
- `GuiCanvas`, `ClickCanvas`: draw, and find out which text was clicked
- `InputAdapter`: puts suggestions into the list of the game
- `PlayerHeads`, `Pictures`, `RoundCorners`: textures
- `mixin`: forward to the classes above and contain no logic themselves

If the display fails, `ChatOverlay` hands over to the chat of the game, so the chat always stays usable.

## A new Minecraft version

Which versions are supported is decided in the [main README](../README.md#supported-minecraft-versions).

1. Copy this module, name it after the version and change `gradle.properties`.
2. Fix what does not compile. Compare the mixins with the new source of the game.
3. Run the tests of [`app-fabric`](../app-fabric) with OpenGL and Vulkan. They describe what an adapter has to do.
4. Add the version to the table in the main README, with the date six months after its release.
5. Remove modules of versions that are not supported any more.

The build can only make one Minecraft version at the moment. The second one needs `ui-owo` and `app-fabric` to be built once
per version, without copying their code.
