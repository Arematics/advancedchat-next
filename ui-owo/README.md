# ui-owo

Turns a tree of `UiNode` into a real screen with owo-lib. No screen of the mod knows owo-lib.

- `OwoUiScreens`: opens screens
- `UiNodeScreen`, `UiNodeComponents`: frame of a screen and one component for every kind of node
- `Theme`: shapes and drawing. The colors come from `UiTheme` and are asked for every frame.
- `FlatButton`, `Switch`, `StepSlider`, `TextField`, `ChoiceButton`, `ColorInput`: the controls. They extend those of
  owo-lib, so keyboard and narrator work like everywhere in the game.

## Good to know

- A new kind of `UiNode` needs a case in `UiNodeComponents`. The compiler tells you, the type is sealed.
- Changes to an open screen go through `UiView.replace`, so focus and scrolling stay.
- There is no official owo-lib for Minecraft 26.3 yet. `scripts/install-owo.sh` builds a pinned community port.
