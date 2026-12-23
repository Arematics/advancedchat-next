# ui

Our own toolkit for screens. It turns a tree of `UiNode` into a screen and draws through `Canvas`, without Minecraft.

| Package | Content |
|---|---|
| `ui` | `Element`, `Flow`, `Scroll`, `Root`: layout, drawing, mouse, keys and focus |
| `control` | Buttons, switches, sliders, text fields, choices, colors. `Theme` has the shapes, the colors come from `UiTheme`. |
| `screen` | `NodeView` makes a screen out of `UiNode` and exchanges parts of it |

- `UiPlatform` is everything the toolkit needs from the game: text fields, sounds, cursors and time.
- Sizes are described with `Length`: fixed, as large as the content, a share, or all the remaining room.
- A new kind of `UiNode` needs a case in `NodeBuilder`. The compiler tells you, the type is sealed.
- Changes to an open screen go through `UiView.replace`, so focus and scrolling stay.

```bash
./gradlew :ui:test
```
