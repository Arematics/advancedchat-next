# platform-mc

Adapter for Minecraft. It is built once for every Minecraft version, together with the code in [`versions`](../versions).

- `TextConverter`, `MessageReader`: text and messages of the game ↔ those of [`api`](../api)
- `ChatOverlay`: shows the chat in place of the one of the game and passes on the mouse
- `GuiCanvas`, `ClickCanvas`: draw, and find out which text was clicked
- `InputAdapter`: puts suggestions into the list of the game
- `PlayerHeads`, `Pictures`, `RoundCorners`: textures
- `ui`: connects the screens of [`ui`](../ui) with the game
- `version`: calls that differ between the versions, only in `versions/<version>/platform-mc`
- `mixin`: forward to the classes above and contain no logic themselves

If the display fails, `ChatOverlay` hands over to the chat of the game, so the chat always stays usable.

How a new Minecraft version is added is described in [`versions`](../versions).
