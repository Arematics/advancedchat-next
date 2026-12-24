# Changelog

Every version has a section here, it becomes the text of the release. Write for players, not about the code.

## Unreleased

## 0.3.0

The first full release, for Minecraft 26.3 and 26.4. The betas are over: your settings, profiles and the setups of servers
keep working after updates.

### Added

- **Minecraft 26.4.** Every release now has one file for each Minecraft version, look for `mc26.3` or `mc26.4` in its name.
  There is still only one plugin for Velocity
- When a server suggests a setup, your chat shows it right in the game: with its windows, tabs, filters and colors, and with
  example messages. A small panel beside it has the options and *Use it*
- Highlight your name when another player writes it, with your own color and a sound if you like: *Players → Highlight my name*.
  Both are off at first
- Share a profile with friends: *Profile → Share profile* copies it as JSON. *Load profile* adds it again, from what you have
  copied or from a file
- For servers: `examples` in a setup are the messages of its preview

### Changed

- The screens do not need owo-lib any more. They look and work as before, and the file is smaller
- Settings, tabs and filters fit more on the screen. Point at a name to see its explanation

### Fixed

- *Only here* now means it: if several of these tabs match a message, only the first one shows and counts it. Before, it was in
  all of them and unread several times. Move a tab further to the left to give it priority
- After joining a server with its own setup, the chat starts in the main window. Before, it started in the last one, so the
  input could already contain the start text of another tab. The same happened after deleting a tab.
- No more error if an update of a server removes a tab while you hold it or its menu is open
- Tabs do not count messages as unread any more that they no longer show, for example after changing what they search for
- A window stays where you moved it, even if the chat closes while you are still holding it
- The number at the arrow down does not count deleted messages any more

## 0.2.1-beta.1

This is a beta and not final yet. Expect bugs, and that files and the API still change.

### Added

- Choose the servers a profile is used on under *Profile → Used on*, out of your server list. Every server has exactly one
  profile. The list shows which one, and choosing a server takes it over.
- Duplicate a profile with its settings, tabs, windows and filters. The copy of a server's profile is your own and gets no
  updates from the server.

### Changed

- If a server has a newer plugin than your mod, only the tabs and filters your version does not know are missing. Before, the
  whole setup was refused. They arrive as soon as you update the mod.
- A damaged profile no longer takes all others with it

## 0.2.0-beta.1

This is a beta and not final yet. Expect bugs, and that files and the API still change.

**If you have used the mod before:** the game remembers that our keys were empty. Reset them once under *Options → Controls →
Key Binds → AdvancedChat* to get the new ones.

### Added

- The logo in the menu behind Esc opens the settings

### Changed

- The arrow keys work while the chat is closed: up opens the chat with your last message, left and right switch tabs, down
  goes to the next unread tab. You can change them in the controls of the game. Nothing changes while the chat is open

## 0.1.1

### Added

- Servers can suggest windows for their tabs
- Profiles: each has its own settings, filters, tabs and windows. Choose one at the top of the settings, every server
  remembers which one you use there. The + next to the list adds one, and a star keeps your favorites on top
- A plugin for Velocity. A network is one server for the mod: one setup for all servers, and nothing happens when you
  change between them
- A profile can be reset: one from a server to what the server suggests, all others to the defaults
- Hotkeys: open the chat with your last message or while you keep moving, switch tabs, jump to unread messages, keep the
  chat visible and switch between favorite profiles. Assign them in the controls of the game
- Tabs can be pinned: they stay in front and cannot be moved or deleted by accident
- A setting that keeps messages visible while the chat is closed

### Changed

- The text size is set for every tab and no longer for the whole window
- Clearer menus: a right click on a tab only changes that tab, ⋮ only the window. Filters are in the settings
- Player heads are off at first, turn them on in *Look*. They are shown after the time
- The setup of a server becomes a profile of its own and no longer mixes with your tabs and filters. Servers ask once more
  if you have used their setup before
- The logo of a server is only shown in the settings and other screens, no longer in the tab bars
- Lists to choose from scroll if they have more than five entries

### Fixed

- The time stands next to the text if a server puts empty lines around a message
- The logo in the settings changes together with the profile, and it is sharp

## 0.1.0-beta.1

First beta, for Minecraft 26.3.

### Added

- Chat windows and tabs, several of them visible at the same time
- Filters that color, replace, hide or announce messages, and tabs that show what they find
- Filters and tabs find the symbols of a resource pack by their names, for example `:item/gui/friend:`.
  The editors show the symbol itself
- Tab bars show whole names. If there are too many tabs, use the arrows or the mouse wheel
- Menu for messages, help while typing, player heads, time and stacked repetitions
- A screen that asks to remove the old AdvancedChat if it is still installed
- Setups and looks suggested by servers, with a plugin for Paper. A logo is only shown after you allow it
