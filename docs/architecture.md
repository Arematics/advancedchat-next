# Architecture

## Only adapters know Minecraft or owo-lib

Both change incompatibly between versions. Everything except the adapters is therefore plain Java:

- Minecraft and owo-lib are not on the classpath of the pure modules, so a wrong import does not compile.
- Data only Minecraft understands, such as click actions and signatures, travels as an opaque `NativeHandle`.
- Ports (`ClientActions`, `Canvas`, `TextMeasurer`, `MainThread`, `UiScreens`) cover only what the mod really needs.
- Screens are described as a tree of `UiNode`. The UI adapter turns it into widgets.
- The extension API contains no Minecraft or owo-lib types.

A version update means a new platform adapter and a rebuilt UI adapter. Logic and extensions stay as they are.

## One history, many views

`MessageHistory` is the only store. Windows, tabs and the log listen to it, so deleting or stacking a message takes effect
everywhere. The original text, signature and indicator of a message are never changed by processing.

## Licensing rules

The project is meant to be published under MIT.

- Never copy or adapt source code, texts or assets from the AdvancedChat mods. They are licensed under MPL-2.0.
- Reading their file formats in order to import settings is fine. Write the importer from scratch.
- Check the license of every new dependency before adding or bundling it.
