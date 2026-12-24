# Architecture

## Only adapters know Minecraft

It changes incompatibly between versions. Everything except the adapters is therefore plain Java:

- Minecraft is not on the classpath of the pure modules, so a wrong import does not compile.
- Data only Minecraft understands, such as click actions and signatures, travels as an opaque `NativeHandle`.
- Ports (`ClientActions`, `Canvas`, `TextMeasurer`, `MainThread`, `UiScreens`) cover only what the mod really needs.
- Screens are described as a tree of `UiNode`. The module `ui` turns it into controls.
- The extension API contains no Minecraft types.
- Mixins contain no logic. They only forward to a normal class of the platform adapter.

## Several Minecraft versions from one source

`platform-mc`, `app-fabric` and `paper` are built once for every folder in `versions`. Such a folder contains the versions of
the dependencies and the few classes that cannot be the same. They have the same name and methods in every folder, so the
shared code calls them without knowing the version. Everything else exists only once and cannot drift apart.

`velocity` knows no Minecraft version and is built once.

## Our own screens

The module `ui` contains everything a screen needs: `Flow` arranges elements in rows and columns, `Scroll` moves what does not
fit, `Root` passes on mouse and keys and knows what is focused. The controls are in `control`, and `NodeView` makes a screen
out of `UiNode`. It draws only through `Canvas`, so it is tested without the game.

- A library for screens would have to be ready for a Minecraft version before we can be. That is why there is none.
- `NodeScreen` in `platform-mc` connects a `Root` with the game. Text fields stay those of the game (`GameTextBox`), so
  selection, clipboard and foreign keyboards work as usual.
- Changed sizes are only noted. The layout is calculated once before the next frame.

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
- Everything dragging can do is also in the menu of the tab, because nobody finds dragging by accident. `FreePlace`
  looks for room for windows opened that way.
- Hidden tabs do not wrap lines. They only count unread messages until they are shown.

## The menus are part of the chat

A right click on a message opens a `ChatMenu`, as do the buttons of a window and a right click on a tab (`TabMenu`). The one of a
tab only changes that tab, the one behind ⋮ the window. It is drawn by `ChatLayout` and is not a screen, so the typed text stays.
`MessageActions` decides what it offers. While it is open nothing below it reacts to the mouse.

- It writes into the input through `ChatDisplay.startInput`, because the input belongs to vanilla.
- Removing a message only affects the own history, the server does not notice it.
- Replying needs a known sender.

## Senders are recognized, not trusted

Many servers send the messages of players as their own. `SenderFinder` runs before the filters and looks for a name
directly before a separator such as ":" or "»". Only tags in brackets may be in between.

- The player list decides what a name is. A text that starts a private message or shows a player when hovered also
  counts, which covers nicknames and players on other servers of a network.
- `ChatMessage.source` stays as received, since the chat options of the game depend on it. Use `isFromPlayer` to ask
  whether a player wrote the message.
- A server can make any text look like a message of a player. Use the result for comfort, never for a security decision.

## The input stays the one of the game

`InputAssistant` only offers text. `InputAdapter` puts it into the suggestion list of the game, so keys, mouse, narration
and the option to turn suggestions off work as usual. Commands are left to the game completely.

- A `SuggestionSource` is asked for every typed letter on the main thread. One that fails is not asked again.
- An open list takes the arrow keys, which normally bring back earlier messages. It only opens by itself for text that
  clearly asks for it, everything else waits for the tab key.
- Completely typed shortcodes are replaced at once, so the player always sees what will be sent.
- `Calculation` has its own small parser. Results that are not exact or too large are not offered.
- Color codes keep all letters and their width, otherwise the cursor would be drawn at the wrong place.

## One look for everything

Screens describe what a button means (`UiNode.Look`), not how it looks. The colors are in `UiTheme`, which a server can
replace, the shapes in `Theme` of `ui`. Colors are asked for every frame, so open screens change with them. `RoundCorners` cuts round corners out of circles made for the real pixels, so they are smooth on every
GUI scale.

## Heads belong to the first line

`ChatWindow` leaves room for a head if the id of the sender is known, also in the following lines of the message.
`PlayerHeads` remembers the players, since their messages stay after they have left. Nothing is looked up on the internet
for players known only by name.

## Filters work on the shown text

`Filters` is an ordinary step of the `MessagePipeline`. The filters are plain data in
`config/advancedchat-next/filters.json`, each one works on the result of the one before.

- The original text stays, so stacking does not depend on filters. Tabs search the original text.
- Tabs can refer to filters by id (`TabMatch.FILTER`). They ask `Filters.finds` for every message, also for old ones, so a
  new filter fills its tab at once. The filter does not need to change anything. Hidden messages never reach the history
  and therefore no tab; a tab that is exclusive does what is meant there.
- New text takes over the click action of the text it replaces. Color codes are read only from the filter, never from the
  message.
- A filter that would make a text longer than 32768 characters does nothing, so filters of strangers cannot fill the memory.
- `PatternSearch` limits the effort of every pattern, also in tabs. It counts steps instead of time, so the result does
  not depend on the computer. After three failures a pattern is not used any more.
- Trying out uses `FilterRun`, which changes text only. Sounds and notices exist only in `Filters`.
- Shared filters come from strangers: they get new ids, have a limited length and anything that is not a filter is refused.
- `UiHandler.onClose` is also called when another screen opens on top, so saving must be repeatable.

## Settings have layers

Values come from the default, the server the profile comes from, or the player; later ones win. Only those of the player are
stored in the profile.

- Values are stored as text. Invalid ones are ignored, unknown keys are kept for extensions that are missing right now.
- A damaged file is copied to `settings.json.broken` before defaults are used.
- A `Setting` needs the texts `advancedchat.setting.<key>` and `advancedchat.setting.<key>.description`, a `SettingsPage`
  needs `advancedchat.page.<id>`. The screen builds itself from that.
- Screens change through `UiView.replace`. Only the named slot is rebuilt, so focus and scrolling stay.

## Profiles are complete

A `Profile` has settings, layout and filters, and shares nothing with the others. `Profiles` decides which one is used: what
the player has chosen on this server, otherwise the one of the server, otherwise the first one.

- The first one always exists. It is stored in `settings.json`, `layout.json` and `filters.json`, all others and the choices
  for the servers in `profiles.json`. `ProfileFiles` only writes what is different.
- Changes always go into the profile that is used. There is no way to change another one, so the chat shows every change.
- `ServerMemory` keeps the one chosen profile of a server, so two profiles can never claim the same one. `ServersScreen`
  shows this, with the saved servers of the game from the port `Servers`.
- `SharedProfile` is a profile as JSON for others. It comes from strangers, so sizes are limited and what is unknown is left
  out. `ProfileSharing` copies and loads it, a file comes from the port `FileChooser`.

## A server suggests, the player decides

`ServerLink` understands the messages of a server. `Profiles` makes a profile out of a setup when the player accepts it, and
remembers for every address what was declined. See [server.md](server.md) for how it works for players and servers.

- Nothing of a setup is used before the player has agreed, and only what was shown. Auto update is the exception the
  player can turn off.
- The accepted setup is stored, so the chat looks right from the first moment after joining.
- Ids of tabs from a server start with `server:`, so an update finds them in the layout of the profile.
- A logo from a server is only unpacked after the player has allowed exactly this picture. Nothing is loaded from URLs.
- Nothing from a server is trusted. `ConfigReader` only knows harmless parts and limits their size and number;
  `Picture` checks the size before anything is unpacked. The mod sends nothing to the server.
- The question always shows the address, which the server cannot choose.
- The plugins use the same reader, so mistakes are found when a file is loaded. Everything that is not Bukkit or Velocity
  is in `server`.
- A network is one server. The connection to a proxy stays when the player changes the server behind it, so
  `AdvancedChat.joinServer` only counts new connections. The plugin on the proxy sends a setup once for each connection and
  drops what servers behind it send.

- What the player sees before agreeing is a second `ChatLayout` from `SetupPreview`. `FreezableChat` shows it in place of the
  real one. Its messages never get into the history, and its filters cannot play sounds.

## Licensing rules

The project is meant to be published under MIT.

- Never copy or adapt source code, texts or assets from the AdvancedChat mods. They are licensed under MPL-2.0.
- Reading their file formats in order to import settings is fine. Write the importer from scratch.
- Check the license of every new dependency before adding or bundling it.
