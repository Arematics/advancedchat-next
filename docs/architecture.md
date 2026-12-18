# Architecture

## Only adapters know Minecraft or owo-lib

Both change incompatibly between versions. Everything except the adapters is therefore plain Java:

- Minecraft and owo-lib are not on the classpath of the pure modules, so a wrong import does not compile.
- Data only Minecraft understands, such as click actions and signatures, travels as an opaque `NativeHandle`.
- Ports (`ClientActions`, `Canvas`, `TextMeasurer`, `MainThread`, `UiScreens`) cover only what the mod really needs.
- Screens are described as a tree of `UiNode`. The UI adapter turns it into widgets.
- The extension API contains no Minecraft or owo-lib types.

- `ui-owo` gets the text conversion passed in and does not depend on a platform module.
- Mixins contain no logic. They only forward to a normal class of the platform adapter.

A version update means a new platform adapter and a rebuilt UI adapter. Logic and extensions stay as they are.

`AdapterTest` in `app-fabric` describes what every adapter has to do. It runs in the real client with OpenGL and Vulkan.

## One history, many views

`MessageHistory` is the only store. Windows, tabs and the log listen to it, so deleting or stacking a message takes effect
everywhere. The original text, signature and indicator of a message are never changed by processing.

## The vanilla chat screen stays

Only the message area is replaced. Input, command suggestions, drafts and narration remain vanilla, so other mods that
extend the chat screen keep working.

- `ChatLayout` arranges the windows. Every tab has its own `ChatWindow`, a view with its own filter and scroll position.
- `ChatWindow` draws through `Canvas`. For clicks it draws once more onto a `ClickCanvas`, which hands the texts to the
  vanilla search. Clicks therefore always match what is shown and behave exactly like in vanilla.
- All vanilla chat options apply.
- If the display fails, or the account is restricted, the vanilla chat takes over. It keeps its own messages all the time.
- A proxy moving the player to another server clears the chat for a moment. `ChatFeed.preserve` keeps the history.

## Windows and tabs are plain data

`Layout` is immutable and always complete: every tab is in exactly one window and no window is empty. A file edited by
hand is repaired the same way. It is stored in `config/advancedchat-next/layout.json`.

- A window without a `Placement` stays where vanilla shows its chat and follows the options of the game.
- Positions are shares of the free room, so a window at an edge stays there when the size of the game changes.
- Smaller windows are always in front. Otherwise a large one could hide them without a way to get them back.
- Only the window under the mouse reacts, so covered text cannot be clicked.
- Hidden tabs do not wrap lines. They only count unread messages until they are shown.

## Settings have layers

Values come from the default, a server suggestion, the player or a server profile; later ones win. A suggestion therefore
never replaces a choice of the player. Only the layer of the player is stored, in `config/advancedchat-next/settings.json`.

- Values are stored as text. Invalid ones are ignored, unknown keys are kept for extensions that are missing right now.
- A damaged file is copied to `settings.json.broken` before defaults are used.
- A `Setting` needs the texts `advancedchat.setting.<key>` and `advancedchat.setting.<key>.description`, a `SettingsPage`
  needs `advancedchat.page.<id>`. The screen builds itself from that.
- Screens change through `UiView.replace`. Only the named slot is rebuilt, so focus and scrolling stay.

## Licensing rules

The project is meant to be published under MIT.

- Never copy or adapt source code, texts or assets from the AdvancedChat mods. They are licensed under MPL-2.0.
- Reading their file formats in order to import settings is fine. Write the importer from scratch.
- Check the license of every new dependency before adding or bundling it.
